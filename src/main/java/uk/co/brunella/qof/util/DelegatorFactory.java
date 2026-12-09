/*
 * Copyright 2007 - 2010 brunella ltd
 *
 * Licensed under the LGPL Version 3 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF
 * THE POSSIBILITY OF SUCH DAMAGE.
 */
package uk.co.brunella.qof.util;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Method;
import uk.co.brunella.qof.codegen.ClassGenerator;
import uk.co.brunella.qof.codegen.GeneratedClassWriter;
import uk.co.brunella.qof.codegen.MethodGenerator;

import java.lang.reflect.Modifier;

import static uk.co.brunella.qof.codegen.Constants.TYPE_boolean;

/**
 * Factory that creates lazily initialized delegator objects for a delegatee class.
 *
 * <p>The generated delegator class extends the delegatee class and overrides each public non-final
 * method. The first call to any of these methods initializes the object by calling the delegatee
 * factory. The delegatee class must have a no-argument constructor that the generated subclass can access.</p>
 *
 * <p>The delegatee factory must declare a static {@code initialize} method whose first parameter is
 * the delegatee object and whose other parameters are of the exact runtime classes of the
 * {@code constructorParameters}:</p>
 *
 * <pre>
 * public class PersonDelegateeFactory {
 *   public static void initialize(Person personDelegatee, Integer id) {
 *     String name = getNameForId(id);
 *     personDelegatee.setName(name);
 *   }
 * }
 *
 * // create a delegator for a person with the id 1
 * Person person = DelegatorFactory.create(Person.class,
 *      PersonDelegateeFactory.class, 1);
 * // person is instantiated but not initialized
 * // the first call to getName() or any other public method of person
 * // calls PersonDelegateeFactory.initialize(person, 1)
 * String name = person.getName();
 * // person is initialized now
 * </pre>
 *
 * <p>Initialization of delegator objects is thread-safe: the delegatee factory is called once per
 * object, and other threads calling a method of the object wait until initialization has finished.
 * Calls that the delegatee factory itself makes on the object during initialization go straight to
 * the delegatee class. If the delegatee factory throws an exception, the object stays uninitialized
 * and the next method call tries again.</p>
 *
 * <p>A separate delegator class is generated for each combination of delegatee class, delegatee
 * factory and constructor parameter types.</p>
 */
public class DelegatorFactory {

    /**
     * Creates a delegator object for a delegatee class.
     *
     * <p>The delegator class is generated on the first call for a combination of delegatee class,
     * delegatee factory and constructor parameter types, and cached afterwards.</p>
     *
     * @param <T>                   type of the delegatee object
     * @param delegateeClass        class of the delegatee object
     * @param delegateeFactory      class with the static {@code initialize} method that initializes the delegatee object
     * @param constructorParameters parameters passed to the delegatee factory; the values must not be {@code null}
     * @return the delegator object
     * @throws RuntimeException if the delegator class cannot be generated or instantiated
     */
    public static <T> T create(Class<T> delegateeClass, Class<?> delegateeFactory, Object... constructorParameters) {
        Class<?>[] constructorParameterTypes = new Class<?>[constructorParameters.length];
        for (int i = 0; i < constructorParameters.length; i++) {
            constructorParameterTypes[i] = constructorParameters[i].getClass();
        }
        // the generated class depends on the parameter types, so they are part of the cache key
        Class<?>[] cacheKey = new Class<?>[constructorParameterTypes.length + 2];
        cacheKey[0] = delegateeClass;
        cacheKey[1] = delegateeFactory;
        System.arraycopy(constructorParameterTypes, 0, cacheKey, 2, constructorParameterTypes.length);

        @SuppressWarnings("unchecked") Class<T> delegatorClass = (Class<T>) ClassGenerationCache.getCachedClass(cacheKey);
        if (delegatorClass == null) {
            try {
                // create new class
                delegatorClass = createClass(delegateeClass, delegateeFactory, constructorParameters);

                // put the newly created class
                ClassGenerationCache.putCachedClass(delegatorClass, cacheKey);
            } catch (Throwable e) {
                ClassGenerationCache.putCachedClass(null, cacheKey);
                throw new RuntimeException(e);
            }
        }

        // create instance
        try {
            return delegatorClass.getConstructor(constructorParameterTypes).newInstance(constructorParameters);
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    private static <T> Class<T> createClass(Class<T> delegateeClass, Class<?> delegateeFactory,
                                            Object... constructorParameters) throws Exception {

        // JDK classes live in the bootstrap class loader that can't see the factory - the delegator
        // belongs to the factory then
        Class<?> neighbor = delegateeClass.getClassLoader() != null ? delegateeClass : delegateeFactory;
        ClassWriter cw = new GeneratedClassWriter(neighbor);
        ClassGenerator ce = new ClassGenerator(cw);

        StringBuilder classNameBuilder = new StringBuilder(delegateeClass.getName()).append('$')
                .append(delegateeFactory.getName()).append("$Delegator");
        // one class per combination of parameter types
        for (Object constructorParameter : constructorParameters) {
            classNameBuilder.append('$').append(constructorParameter.getClass().getName().replace('.', '_'));
        }
        String className = classNameBuilder.toString();
        if (className.startsWith("java")) {
            className = "$" + className;
        }

        Type[] delegateeInterfaces = getInterfaceTypes(delegateeClass);

        ce.beginClass(ClassGenerator.CLASS_FILE_VERSION, Opcodes.ACC_PUBLIC, className, Type.getType(delegateeClass), delegateeInterfaces,
                "<generated>");

        createConstructorAndFields(ce, constructorParameters);

        createInitializeMethod(ce, delegateeFactory, delegateeClass, constructorParameters);
        createMethods(ce, delegateeClass);

        ce.endClass();

        return DefineClassHelper.defineClass(className, cw.toByteArray(), neighbor);
    }

    private static void createConstructorAndFields(ClassGenerator ce, Object[] constructorParameters) {
        // $$initialized is only set after successful initialization, volatile so that other threads see
        // the initialized state; $$initializing (guarded by the lock in $initialize) lets calls made by
        // the delegatee factory itself through to the delegatee
        ce.declareField(Opcodes.ACC_PRIVATE | Opcodes.ACC_VOLATILE, "$$initialized", TYPE_boolean, null);
        ce.declareField(Opcodes.ACC_PRIVATE, "$$initializing", TYPE_boolean, null);
        for (int i = 0; i < constructorParameters.length; i++) {
            ce.declareField(Opcodes.ACC_PRIVATE, "$$" + i, Type.getType(constructorParameters[i].getClass()), null);
        }

        Method sigConstructor = new Method("<init>", Type.VOID_TYPE, getTypes(constructorParameters));
        String[] parameterNames = new String[constructorParameters.length];
        for (int i = 0; i < parameterNames.length; i++) {
            parameterNames[i] = "parameter" + i;
        }
        MethodGenerator co = ce.beginMethod(Opcodes.ACC_PUBLIC, sigConstructor, null, parameterNames);
        co.loadThis();
        co.invokeConstructor(ce.getSuperType(), new Method("<init>", "()V"));
        // store constructor parameters
        for (int i = 0; i < constructorParameters.length; i++) {
            co.loadThis();
            co.loadArg(i);
            co.putField("$$" + i);
        }
        co.returnValue();
        co.endMethod();
    }

    private static void createMethods(ClassGenerator ce, Class<?> delegateeClass) {
        for (java.lang.reflect.Method method : delegateeClass.getMethods()) {
            createMethod(ce, method);
        }
    }

    private static void createInitializeMethod(ClassGenerator ce, Class<?> delegateeFactory, Class<?> delegateeClass,
                                               Object[] constructorParameters) {
        // private synchronized void $initialize() {
        //     if ($$initialized || $$initializing) return;
        //     $$initializing = true;
        //     try {
        //         Factory.initialize(this, $$0, ...);
        //     } catch (Throwable t) {
        //         $$initializing = false;
        //         throw t;
        //     }
        //     $$initialized = true;
        //     $$initializing = false;
        // }
        MethodGenerator co = ce.beginMethod(Opcodes.ACC_PRIVATE + Opcodes.ACC_SYNCHRONIZED, new Method("$initialize",
                "()V"), null);
        Label labelReturn = co.newLabel();
        co.loadThis();
        co.getField("$$initialized");
        co.ifZCmp(MethodGenerator.NE, labelReturn);
        co.loadThis();
        co.getField("$$initializing");
        co.ifZCmp(MethodGenerator.NE, labelReturn);

        co.loadThis();
        co.push(true);
        co.putField("$$initializing");

        StringBuilder sb = new StringBuilder();
        sb.append("(L").append(Type.getType(delegateeClass).getInternalName()).append(';');
        for (int i = 0; i < constructorParameters.length; i++) {
            sb.append('L').append(Type.getType(constructorParameters[i].getClass()).getInternalName()).append(';');
        }
        sb.append(")V");
        String desc = sb.toString();

        Label tryStart = co.mark();
        co.loadThis();
        for (int i = 0; i < constructorParameters.length; i++) {
            co.loadThis();
            co.getField("$$" + i);
        }
        co.invokeStatic(Type.getType(delegateeFactory), new Method("initialize", desc), delegateeFactory.isInterface());
        Label tryEnd = co.mark();
        Label labelSuccess = co.newLabel();
        co.goTo(labelSuccess);

        // exception handler - the exception is on the stack
        co.catchException(tryStart, tryEnd, null);
        co.loadThis();
        co.push(false);
        co.putField("$$initializing");
        co.throwException();

        co.mark(labelSuccess);
        co.loadThis();
        co.push(true);
        co.putField("$$initialized");
        co.loadThis();
        co.push(false);
        co.putField("$$initializing");

        co.mark(labelReturn);
        co.returnValue();
        co.endMethod();
    }

    private static void createMethod(ClassGenerator ce, java.lang.reflect.Method method) {
        if (Modifier.isFinal(method.getModifiers())) {
            return;
        }
        Method methodSignature = ReflectionUtils.getMethodSignature(method);
        MethodGenerator co = ce.beginMethod(Opcodes.ACC_PUBLIC, methodSignature, getTypes(method.getExceptionTypes()),
                ReflectionUtils.getParameterNames(method));
        // call delegatee
        co.loadThis();
        co.getField("$$initialized");
        Label labelInitialized = co.newLabel();
        co.ifZCmp(MethodGenerator.NE, labelInitialized);
        co.loadThis();
        co.invokeVirtualThis(new Method("$initialize", "()V"));
        co.mark(labelInitialized);
        co.loadThis();
        int num = method.getParameterTypes().length;
        for (int i = 0; i < num; i++) {
            co.loadArg(i);
        }
        co.invokeSuper();
        co.returnValue();
        co.endMethod();
    }

    private static Type[] getInterfaceTypes(Class<?> clazz) {
        Class<?>[] interfaces = clazz.getInterfaces();
        return getTypes(interfaces);
    }

    private static Type[] getTypes(Class<?>[] classes) {
        Type[] types = new Type[classes.length];
        for (int i = 0; i < classes.length; i++) {
            types[i] = Type.getType(classes[i]);
        }
        return types;
    }

    private static Type[] getTypes(Object[] objs) {
        Type[] types = new Type[objs.length];
        for (int i = 0; i < objs.length; i++) {
            types[i] = Type.getType(objs[i].getClass());
        }
        return types;
    }
}
