/*
 * Copyright 2010 brunella ltd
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
package uk.co.brunella.qof.codegen.enhancer;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import uk.co.brunella.qof.codegen.Block;
import uk.co.brunella.qof.codegen.ClassGenerator;
import uk.co.brunella.qof.codegen.GeneratedClassWriter;
import uk.co.brunella.qof.codegen.EmitUtils;
import uk.co.brunella.qof.codegen.Local;
import uk.co.brunella.qof.codegen.MethodGenerator;
import uk.co.brunella.qof.session.DefaultSessionRunner;
import uk.co.brunella.qof.session.TransactionManagementType;
import uk.co.brunella.qof.session.UseDefaultSessionRunner;
import uk.co.brunella.qof.session.UseSessionContext;
import uk.co.brunella.qof.util.DefineClassHelper;
import uk.co.brunella.qof.util.ReflectionUtils;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Enhances methods that are annotated with {@code @UseDefaultSessionRunner}.
 *
 * <p>For each annotated method, a class implementing {@code TransactionRunnable} is generated
 * that calls the original method, and the method is overridden to execute that runnable with
 * the {@code DefaultSessionRunner}. The query definition class must be annotated with
 * {@code @UseSessionContext}; otherwise a {@code RuntimeException} is thrown.</p>
 *
 * @see UseDefaultSessionRunner
 * @see DefaultSessionRunner
 * @since 1.1.0
 */
public class SessionRunnerEnhancer implements QueryObjectClassEnhancer {

    public <T> Class<T> enhance(Class<T> queryDefinitionClass, Class<T> superClass) {
        // find methods annotated with @UseDefaultSessionRunner
        List<Method> annotatedMethods = getAllAnnotatedMethods(queryDefinitionClass, superClass);
        if (!annotatedMethods.isEmpty()) {
            if (!queryDefinitionClass.isAnnotationPresent(UseSessionContext.class)) {
                throw new RuntimeException("UseDefaultSessionRunner requires UseSessionContext annotation");
            }
            return generateClass(queryDefinitionClass, superClass, annotatedMethods, queryDefinitionClass.getAnnotation(UseSessionContext.class));
        }

        return superClass;
    }

    private <T> List<Method> getAllAnnotatedMethods(Class<T> queryDefinitionClass, Class<T> superClass) {
        Map<String, Method> annotatedMethods = new HashMap<>();

        // find annotated methods starting with super class
        findAnnotatedMethods(superClass, annotatedMethods);
        findAnnotatedMethods(queryDefinitionClass, annotatedMethods);

        return new ArrayList<>(annotatedMethods.values());
    }

    private void findAnnotatedMethods(Class<?> clazz,
                                      Map<String, Method> annotatedMethods) {
        while (clazz != null) {
            for (Method method : clazz.getDeclaredMethods()) {
                if (method.isAnnotationPresent(UseDefaultSessionRunner.class)) {
                    String signature = methodSignature(method);
                    if (!annotatedMethods.containsKey(signature)) {
                        annotatedMethods.put(signature, method);
                    }
                }
            }
            clazz = clazz.getSuperclass();
        }
    }

    private String methodSignature(Method method) {
        StringBuilder sb = new StringBuilder();
        sb.append(method.getName());
        sb.append('(');
        boolean first = true;
        for (Class<?> parameter : method.getParameterTypes()) {
            if (!first) {
                sb.append(',');
            }
            sb.append(parameter.getName());
            first = false;
        }
        sb.append(')');
        return sb.toString();
    }

    /*
     * Generates a class that inherits from the super class and implements all methods annotated by @UseDefaultSessionRunner
     */
    private <T> Class<T> generateClass(Class<T> queryDefinitionClass, Class<T> superClass,
                                       List<Method> annotatedMethods, UseSessionContext sessionContext) {
        ClassWriter cw = new GeneratedClassWriter(superClass);
        ClassGenerator ce = new ClassGenerator(cw);

        ce.beginClass(ClassGenerator.CLASS_FILE_VERSION, Opcodes.ACC_PUBLIC, getClassName(superClass),
                Type.getType(superClass), null, "<generated>");

        addConstructors(ce, superClass);

        int index = 0;
        for (Method method : annotatedMethods) {
            Class<?> clazz = superClass;
            Method enhancedMethod = null;
            while (clazz != null) {
                try {
                    enhancedMethod = clazz.getDeclaredMethod(method.getName(), method.getParameterTypes());
                    break;
                } catch (Exception ignored) {
                }
                clazz = clazz.getSuperclass();
            }
            if (enhancedMethod == null) {
                throw new RuntimeException("Could not find matching method for " + method);
            }

            if (Modifier.isAbstract(enhancedMethod.getModifiers())) {
                throw new RuntimeException("Abstract method cannot be enhanced: " + enhancedMethod);
            }

            // parameter names from the annotated method - the generated super class has none
            String[] parameterNames = ReflectionUtils.getParameterNames(method);
            org.objectweb.asm.commons.Method sigAccessMethod = generateStaticAccessorMethod(ce, enhancedMethod, index, parameterNames);

            Type runnable = generateTransactionRunnable(superClass, ce.getClassType(), enhancedMethod, index, sigAccessMethod, parameterNames);

            UseDefaultSessionRunner annotation = method.getAnnotation(UseDefaultSessionRunner.class);
            generateEnhancedMethod(ce, enhancedMethod, sessionContext, annotation, runnable, parameterNames);

            index++;
        }

        ce.endClass();

        try {
            return DefineClassHelper.defineClass(getClassName(superClass), cw.toByteArray(), superClass);
        } catch (Exception e) {
            throw new RuntimeException("SessionRunnerEnhancer could not create new class", e);
        }
    }

    /*
     * Generate static access$x methods
     */
    private org.objectweb.asm.commons.Method generateStaticAccessorMethod(ClassGenerator ce, Method enhancedMethod, int index, String[] parameterNames) {
        Class<?>[] params = enhancedMethod.getParameterTypes();
        org.objectweb.asm.Type[] paramTypes = new org.objectweb.asm.Type[params.length + 1];
        paramTypes[0] = ce.getClassType();
        for (int i = 0; i < params.length; i++) {
            paramTypes[i + 1] = org.objectweb.asm.Type.getType(params[i]);
        }

        org.objectweb.asm.commons.Method sigAccessMethod = new org.objectweb.asm.commons.Method("access$" + index, org.objectweb.asm.Type.getType(enhancedMethod.getReturnType()), paramTypes);

        Type[] exceptionTypes = getExceptionTypes(enhancedMethod);
        MethodGenerator co = ce.beginMethod(Modifier.STATIC, sigAccessMethod, exceptionTypes,
                withLeadingName("instance", parameterNames));

        co.loadArgs(0, paramTypes.length);

        // use invokespecial to call
        co.invokeConstructor(Type.getType(enhancedMethod.getDeclaringClass()), ReflectionUtils.getMethodSignature(enhancedMethod));
        co.returnValue();

        co.endMethod();

        return sigAccessMethod;
    }

    /*
     * Generates a class implementing TransactionRunnable:
     * - constructor takes outer class instance and all parameters of the delegated method and stores
     *   them in final fields
     * - implementation of run method calls static access$x method in outer class
     */
    private Type generateTransactionRunnable(Class<?> superClass, Type outerClass, Method enhancedMethod, int index, org.objectweb.asm.commons.Method sigAccessMethod, String[] parameterNames) {
        String className = outerClass.getClassName() + "$" + (index + 1);

        Class<?>[] parameterTypes = enhancedMethod.getParameterTypes();
        ClassWriter cw = new GeneratedClassWriter(superClass);
        ClassGenerator ce = new ClassGenerator(cw);

        ce.beginClass(ClassGenerator.CLASS_FILE_VERSION, 0, className,
                null, new Type[]{uk.co.brunella.qof.codegen.Constants.TYPE_TransactionRunnable}, "<generated>");

        // create fields
        ce.declareField(Opcodes.ACC_FINAL, "this$1", outerClass, null);
        for (int i = 0; i < parameterTypes.length; i++) {
            ce.declareField(Opcodes.ACC_FINAL, "val$v" + i, Type.getType(parameterTypes[i]), null);
        }

        // create constructor
        org.objectweb.asm.commons.Method sigConstructor = getTransactionRunnableConstructorSignature(outerClass, enhancedMethod);
        MethodGenerator co = ce.beginMethod(0, sigConstructor, null,
                withLeadingName("outer", parameterNames));

        co.loadThis();
        co.loadArg(0);
        co.putField("this$1");

        for (int i = 0; i < parameterTypes.length; i++) {
            co.loadThis();
            co.loadArg(i + 1);
            co.putField("val$v" + i);
        }

        co.loadThis();
        co.invokeConstructor(ce.getSuperType(), new org.objectweb.asm.commons.Method("<init>", "()V"));
        co.returnValue();
        co.endMethod();

        // create run method
        // Object run(Connection connection, Object... arguments) throws SQLException;
        co = ce.beginMethod(Opcodes.ACC_PUBLIC, uk.co.brunella.qof.codegen.Constants.SIG_TransactionRunnable_run,
                new Type[]{uk.co.brunella.qof.codegen.Constants.TYPE_SQLException}, new String[]{"connection", "arguments"});

        Block tryBlock = co.beginBlock();

        // return access$x(OuterClass.this, parameter, ...);
        co.loadThis();
        co.getField("this$1");

        for (int i = 0; i < parameterTypes.length; i++) {
            co.loadThis();
            co.getField("val$v" + i);
        }

        co.invokeStatic(outerClass, sigAccessMethod);

        if (enhancedMethod.getReturnType() == Void.TYPE) {
            co.aconstNull();
        } else if (enhancedMethod.getReturnType().isPrimitive()) {
            EmitUtils.boxUsingValueOf(co, Type.getType(enhancedMethod.getReturnType()));
        }

        co.returnValue();

        tryBlock.end();

        EmitUtils.emitCatchException(co, tryBlock, uk.co.brunella.qof.codegen.Constants.TYPE_SystemException);
        Local localException = co.makeLocal("exception", uk.co.brunella.qof.codegen.Constants.TYPE_SystemException);
        Label labelNotSQLException = co.newLabel();
        co.storeLocal(localException);

        co.loadLocal(localException);
        co.invokeVirtual(uk.co.brunella.qof.codegen.Constants.TYPE_SystemException, uk.co.brunella.qof.codegen.Constants.SIG_getCause);
        co.instanceOf(uk.co.brunella.qof.codegen.Constants.TYPE_SQLException);
        co.ifZCmp(MethodGenerator.EQ, labelNotSQLException);

        co.loadLocal(localException);
        co.invokeVirtual(uk.co.brunella.qof.codegen.Constants.TYPE_SystemException, uk.co.brunella.qof.codegen.Constants.SIG_getCause);
        co.checkCast(uk.co.brunella.qof.codegen.Constants.TYPE_SQLException);
        co.throwException();

        co.mark(labelNotSQLException);
        co.newInstance(uk.co.brunella.qof.codegen.Constants.TYPE_SQLException);
        co.dup();
        co.loadLocal(localException);
        co.invokeVirtual(uk.co.brunella.qof.codegen.Constants.TYPE_SystemException, uk.co.brunella.qof.codegen.Constants.SIG_getMessage);
        co.invokeConstructor(uk.co.brunella.qof.codegen.Constants.TYPE_SQLException, new org.objectweb.asm.commons.Method("<init>", "(Ljava/lang/String;)V"));
        co.throwException();

        co.endMethod();

        ce.endClass();

        try {
            DefineClassHelper.defineClass(className, cw.toByteArray(), superClass);
        } catch (Exception e) {
            throw new RuntimeException("SessionRunnerEnhancer could not create new class", e);
        }

        return ce.getClassType();
    }

    private org.objectweb.asm.commons.Method getTransactionRunnableConstructorSignature(Type outerType, Method method) {
        Class<?>[] params = method.getParameterTypes();
        org.objectweb.asm.Type[] paramTypes = new org.objectweb.asm.Type[params.length + 1];
        paramTypes[0] = outerType;
        for (int i = 0; i < params.length; i++) {
            paramTypes[i + 1] = org.objectweb.asm.Type.getType(params[i]);
        }

        return new org.objectweb.asm.commons.Method("<init>", org.objectweb.asm.Type.VOID_TYPE, paramTypes);
    }

    /*
     * Generates enhanced method:
     * - Use DefaultSessionRunner.executeXYZ(new TransactionRunnable(), sessionContextName, sessionPolicy, transactionManagementType
     * - Exception handling: SystemException is unwrapped
     */
    private void generateEnhancedMethod(ClassGenerator ce, Method enhancedMethod,
                                        UseSessionContext sessionContext, UseDefaultSessionRunner annotation, Type transactionRunnable,
                                        String[] parameterNames) {
        org.objectweb.asm.commons.Method sigMethod = ReflectionUtils.getMethodSignature(enhancedMethod);

        Type[] exceptionTypes = getExceptionTypes(enhancedMethod);
        MethodGenerator co = ce.beginMethod(enhancedMethod.getModifiers(), sigMethod, exceptionTypes,
                parameterNames);

        co.newInstance(transactionRunnable);
        co.dup();
        co.loadThis();
        co.loadArgs();
        co.invokeConstructor(transactionRunnable, getTransactionRunnableConstructorSignature(ce.getClassType(), enhancedMethod));
        // SessionContext name
        co.push(sessionContext.name());
        co.getStatic(uk.co.brunella.qof.codegen.Constants.TYPE_SessionPolicy, annotation.sessionPolicy().name(), uk.co.brunella.qof.codegen.Constants.TYPE_SessionPolicy);
        co.push(0);
        co.newArray(uk.co.brunella.qof.codegen.Constants.TYPE_Object);

        if (annotation.transactionManagementType() == TransactionManagementType.BEAN) {
            co.invokeStatic(uk.co.brunella.qof.codegen.Constants.TYPE_DefaultSessionRunner, uk.co.brunella.qof.codegen.Constants.SIG_DefaultSessionRunner_executeBeanManaged);
        } else if (annotation.transactionManagementType() == TransactionManagementType.CONTAINER) {
            co.invokeStatic(uk.co.brunella.qof.codegen.Constants.TYPE_DefaultSessionRunner, uk.co.brunella.qof.codegen.Constants.SIG_DefaultSessionRunner_executeContainerManaged);
        } else {
            co.invokeStatic(uk.co.brunella.qof.codegen.Constants.TYPE_DefaultSessionRunner, uk.co.brunella.qof.codegen.Constants.SIG_DefaultSessionRunner_execute);
        }
        if (enhancedMethod.getReturnType().isPrimitive()) {
            Type boxedType = Type.getType(ReflectionUtils.box(enhancedMethod.getReturnType()));
            co.checkCast(boxedType);
            EmitUtils.unboxUsingXValue(co, boxedType);
        } else {
            co.checkCast(Type.getType(enhancedMethod.getReturnType()));
        }

        co.returnValue();

        co.endMethod();
    }

    private Type[] getExceptionTypes(Method method) {
        Class<?>[] exceptions = method.getExceptionTypes();
        Type[] exceptionTypes = new Type[exceptions.length];
        for (int i = 0; i < exceptions.length; i++) {
            exceptionTypes[i] = Type.getType(exceptions[i]);
        }
        return exceptionTypes;
    }

    private static String[] withLeadingName(String name, String[] names) {
        if (names == null) {
            return null;
        }
        String[] result = new String[names.length + 1];
        result[0] = name;
        System.arraycopy(names, 0, result, 1, names.length);
        return result;
    }

    private String getClassName(Class<?> baseClass) {
        return baseClass.getName() + "$SubmissionRunner";
    }

    private void addConstructors(ClassGenerator ce, Class<?> superClass) {
        Constructor<?>[] superConstructors = superClass.getDeclaredConstructors();
        for (Constructor<?> superConstuctor : superConstructors) {
            addConstructor(ce, superConstuctor);
        }
    }

    private void addConstructor(ClassGenerator ce, Constructor<?> superConstructor) {
        org.objectweb.asm.commons.Method sigConstructor = ReflectionUtils.getConstructorSignature(superConstructor);
        MethodGenerator co = ce.beginMethod(superConstructor.getModifiers(), sigConstructor, null,
                ReflectionUtils.getParameterNames(superConstructor));
        co.loadThis();
        for (int i = 0; i < superConstructor.getParameterTypes().length; i++) {
            co.loadArg(i);
        }
        co.invokeConstructor(ce.getSuperType(), sigConstructor);
        co.returnValue();
        co.endMethod();
    }

}
