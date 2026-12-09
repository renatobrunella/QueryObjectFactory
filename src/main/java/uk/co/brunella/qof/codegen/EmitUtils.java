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
package uk.co.brunella.qof.codegen;

import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Method;
import uk.co.brunella.qof.BaseQuery;
import uk.co.brunella.qof.mapping.Mapper;

import java.lang.reflect.Constructor;

/**
 * Internal - utility methods that emit common bytecode sequences.
 */
public class EmitUtils {

    private EmitUtils() {
    }

    /**
     * Emits code that boxes the primitive value on top of the stack by calling the static
     * {@code valueOf} method of the corresponding wrapper type.
     *
     * @param co            the method generator
     * @param primitiveType primitive type
     */
    public static void boxUsingValueOf(MethodGenerator co, Type primitiveType) {
        if (primitiveType.equals(Constants.TYPE_byte)) {
            co.invokeStatic(Constants.TYPE_Byte, Constants.SIG_Byte_valueOf);
        } else if (primitiveType.equals(Constants.TYPE_short)) {
            co.invokeStatic(Constants.TYPE_Short, Constants.SIG_Short_valueOf);
        } else if (primitiveType.equals(Constants.TYPE_int)) {
            co.invokeStatic(Constants.TYPE_Integer, Constants.SIG_Integer_valueOf);
        } else if (primitiveType.equals(Constants.TYPE_long)) {
            co.invokeStatic(Constants.TYPE_Long, Constants.SIG_Long_valueOf);
        } else if (primitiveType.equals(Constants.TYPE_float)) {
            co.invokeStatic(Constants.TYPE_Float, Constants.SIG_Float_valueOf);
        } else if (primitiveType.equals(Constants.TYPE_double)) {
            co.invokeStatic(Constants.TYPE_Double, Constants.SIG_Double_valueOf);
        } else if (primitiveType.equals(Constants.TYPE_char)) {
            co.invokeStatic(Constants.TYPE_Character, Constants.SIG_Character_valueOf);
        } else if (primitiveType.equals(Constants.TYPE_boolean)) {
            co.invokeStatic(Constants.TYPE_Boolean, Constants.SIG_Boolean_valueOf);
        }
    }

    /**
     * Emits code that unboxes the wrapper object on top of the stack by calling its
     * {@code xxxValue()} method, for example {@code intValue()}.
     *
     * @param co        the method generator
     * @param boxedType the boxed type
     */
    public static void unboxUsingXValue(MethodGenerator co, Type boxedType) {
        if (boxedType.equals(Constants.TYPE_Byte)) {
            co.invokeVirtual(Constants.TYPE_Byte, Constants.SIG_Byte_byteValue);
        } else if (boxedType.equals(Constants.TYPE_Short)) {
            co.invokeVirtual(Constants.TYPE_Short, Constants.SIG_Short_shortValue);
        } else if (boxedType.equals(Constants.TYPE_Integer)) {
            co.invokeVirtual(Constants.TYPE_Integer, Constants.SIG_Integer_intValue);
        } else if (boxedType.equals(Constants.TYPE_Long)) {
            co.invokeVirtual(Constants.TYPE_Long, Constants.SIG_Long_longValue);
        } else if (boxedType.equals(Constants.TYPE_Float)) {
            co.invokeVirtual(Constants.TYPE_Float, Constants.SIG_Float_floatValue);
        } else if (boxedType.equals(Constants.TYPE_Double)) {
            co.invokeVirtual(Constants.TYPE_Double, Constants.SIG_Double_doubleValue);
        } else if (boxedType.equals(Constants.TYPE_Character)) {
            co.invokeVirtual(Constants.TYPE_Character, Constants.SIG_Character_charValue);
        } else if (boxedType.equals(Constants.TYPE_Boolean)) {
            co.invokeVirtual(Constants.TYPE_Boolean, Constants.SIG_Boolean_booleanValue);
        }
    }


    /**
     * Emits code that calls {@code close()} on the object held by the local variable.
     *
     * @param co    the method generator
     * @param local the local
     */
    public static void emitClose(MethodGenerator co, Local local) {
        co.loadLocal(local);
        co.invokeInterface(local.getType(), Constants.SIG_close);
    }

    /**
     * Emits code that calls {@code getConnection()} and stores the returned connection in the
     * local connection variable. If the query object class defines a
     * {@code postGetConnection(Connection)} method, the code also calls it with the connection.
     *
     * @param co              the method generator
     * @param generator       the query object generator
     * @param localConnection the local to store the connection
     * @see BaseQuery#getConnection()
     */
    public static void emitGetConnection(MethodGenerator co, QueryObjectGenerator generator, Local localConnection) {
        co.loadThis();
        co.invokeVirtual(Type.getType(generator.getClassNameType()), Constants.SIG_getConnection);
        co.storeLocal(localConnection);
        if (generator.getPostGetConnectionMethod() != null) {
            // emit a call to postGetConnection(connection)
            co.loadThis();
            co.loadLocal(localConnection);
            co.invokeVirtual(Type.getType(generator.getPostGetConnectionMethod().getDeclaringClass()), Constants.SIG_postGetConnection);
        }
    }

    /**
     * Emits code that calls {@code ungetConnection(Connection)} with the connection held by the
     * local connection variable.
     *
     * @param co              the method generator
     * @param generator       the query object generator
     * @param localConnection the local that holds the connection
     * @see BaseQuery#ungetConnection(java.sql.Connection)
     */
    public static void emitUngetConnection(MethodGenerator co, QueryObjectGenerator generator, Local localConnection) {
        co.loadThis();
        co.loadLocal(localConnection);
        co.invokeVirtual(Type.getType(generator.getClassNameType()), Constants.SIG_ungetConnection);
    }

    public static void emitCatchException(MethodGenerator co, Block tryBlock, Type exception) {
        Label label = co.newLabel();
        co.mark(label);
        if (exception == null) {
            co.visitTryCatchBlock(tryBlock.getStart(), tryBlock.getEnd(), label, null);
        } else {
            co.visitTryCatchBlock(tryBlock.getStart(), tryBlock.getEnd(), label, exception.getInternalName());
        }
    }

    public static void createAndStoreNewResultObject(MethodGenerator co, Mapper mapper, Local localResultSet, Local localStoreResult) {
        // constructor mappings
        Local[] constructorParameters = new Local[mapper.getNumberOfConstructorParameters()];
        ResultMappingGenerator rmp = new ResultMappingGenerator(co, localResultSet, null, null, true, constructorParameters);
        mapper.acceptResultMappers(rmp);

        if (mapper.getStaticFactoryMethod() == null) {
            // create a new instance of the result object
            co.newInstance(localStoreResult.getType());
            co.dup();

            // push constructor parameters on stack (if any)
            for (Local constructorParameter : constructorParameters) {
                co.loadLocal(constructorParameter);
            }
            if (mapper.getConstructor() == null && mapper.getStaticFactoryMethod() == null) {
                // invoke default constructor
                co.invokeConstructor(localStoreResult.getType());
            } else {
                // invoke constructor with parameters
                Method constructorSignature = createConstructorSignature(mapper.getConstructor());
                co.invokeConstructor(localStoreResult.getType(), constructorSignature);
            }

        } else {
            // use a static factory method to create result object

            // push parameters on stack (if any)
            for (Local constructorParameter : constructorParameters) {
                co.loadLocal(constructorParameter);
            }
            // call static factory method to create result object
            Method staticFactoryMethodSignature = createMethodSignature(mapper.getStaticFactoryMethod());
            Class<?> factoryClass = mapper.getStaticFactoryMethod().getDeclaringClass();
            co.invokeStatic(Type.getType(factoryClass), staticFactoryMethodSignature, factoryClass.isInterface());

        }
        co.storeLocal(localStoreResult);
    }

    private static Method createConstructorSignature(Constructor<?> constructor) {
        Class<?>[] constructorParameterTypes = constructor.getParameterTypes();
        Type[] parameterTypes = new Type[constructorParameterTypes.length];
        for (int i = 0; i < constructorParameterTypes.length; i++) {
            parameterTypes[i] = Type.getType(constructorParameterTypes[i]);
        }
        return new Method("<init>", Type.getType(void.class), parameterTypes);
    }

    private static Method createMethodSignature(java.lang.reflect.Method method) {
        Class<?>[] constructorParameterTypes = method.getParameterTypes();
        Type[] parameterTypes = new Type[constructorParameterTypes.length];
        for (int i = 0; i < constructorParameterTypes.length; i++) {
            parameterTypes[i] = Type.getType(constructorParameterTypes[i]);
        }
        return new Method(method.getName(), Type.getType(method.getReturnType()), parameterTypes);
    }

}
