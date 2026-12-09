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
package uk.co.brunella.qof.adapter;

import org.objectweb.asm.commons.Method;
import uk.co.brunella.qof.codegen.MethodGenerator;
import uk.co.brunella.qof.codegen.Local;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import uk.co.brunella.qof.QueryObjectFactory;
import uk.co.brunella.qof.codegen.Constants;
import uk.co.brunella.qof.mapping.ParameterMapping;
import uk.co.brunella.qof.mapping.ResultMapping;
import uk.co.brunella.qof.util.CallStackIntrospector;

import java.util.HashSet;
import java.util.Set;

/**
 * Generator mapping adapter for Java enumerations.
 *
 * <p>The default enum adapter uses {@code name()} to map an enumeration constant to a
 * {@code VARCHAR} and the static {@code valueOf(String)} method to map it back.</p>
 * <p>Clients can call {@link #register(String, String, String)} to register an enumeration
 * adapter that uses other methods, such as {@code toString()}, to map enumerations to and
 * from strings.</p>
 *
 * @see #register()
 * @see #register(String, String, String)
 */
public class EnumerationAdapter implements GeneratorMappingAdapter {

    private static Set<Class<?>> typeSet;

    static {
        typeSet = new HashSet<>();
        typeSet.add(Enum.class);
    }

    private String stringMethodName;
    private String enumerationMethodName;

    protected EnumerationAdapter(String stringMethodName, String enumerationMethodName) {
        this.stringMethodName = stringMethodName;
        this.enumerationMethodName = enumerationMethodName;
    }

    /**
     * Registers the mapping adapter globally with the default name "enum".
     */
    public static void register() {
        QueryObjectFactoryDelegator.registerMapper_(null, "enum", new EnumerationAdapter("name", "valueOf"));
    }

    /**
     * Registers the mapping adapter with the given name for the class loader of the calling class.
     *
     * @param typeName              the type name to use in parameter and result definitions
     * @param stringMethodName      name of the instance method that returns the string representation
     *                              of an enumeration constant, such as {@code name} or {@code toString}
     * @param enumerationMethodName name of the static method that returns the enumeration constant for
     *                              a string, such as {@code valueOf}
     */
    public static void register(String typeName, String stringMethodName, String enumerationMethodName) {
        Class<?> caller = CallStackIntrospector.getCaller();
        QueryObjectFactoryDelegator.registerMapper_(caller, typeName, new EnumerationAdapter(stringMethodName, enumerationMethodName));
    }

    public void generateFromResult(ResultMapping resultMapping, MethodGenerator co, Local result, int[] indexes) {
        co.loadLocal(result);
        co.push(indexes[0]);
        co.invokeInterface(result.getType(), Constants.SIG_getString);
        emitProcessResult(resultMapping, co);
    }

    public void generateFromResultSet(ResultMapping resultMapping, MethodGenerator co, Local resultSet, String[] columns) {
        co.loadLocal(resultSet);
        co.push(columns[0]);
        co.invokeInterface(Constants.TYPE_ResultSet, Constants.SIG_getStringNamed);
        emitProcessResult(resultMapping, co);
    }

    private void emitProcessResult(ResultMapping resultMapping, MethodGenerator co) {
        Local localResult = co.makeLocal("result", Constants.TYPE_String);
        co.storeLocal(localResult);
        Label labelNull = co.newLabel();
        co.loadLocal(localResult);
        co.ifNull(labelNull);
        co.loadLocal(localResult);
        Type enumType;
        if (resultMapping.getConstructor() != null) {
            enumType = Type.getType(resultMapping.getConstructor()
                    .getParameterTypes()[resultMapping.getConstructorParameter() - 1]);
        } else if (resultMapping.getMapKeyType() != null) {
            enumType = Type.getType(resultMapping.getMapKeyType());
        } else {
            enumType = Type.getType(resultMapping.getType());
        }
        co.invokeStatic(enumType, new Method(enumerationMethodName, "(Ljava/lang/String;)" + enumType.getDescriptor()));
        Label labelEnd = co.newLabel();
        co.goTo(labelEnd);
        co.mark(labelNull);
        co.aconstNull();
        co.mark(labelEnd);
    }

    public void generateToPreparedStatement(ParameterMapping parameterMapping, MethodGenerator co, Local preparedStatement, int[] indexes, Local indexOffset) {
        Local localEnum = co.makeLocal("enumValue", Constants.TYPE_Object);
        Label labelNull = co.newLabel();
        Label labelEnd = co.newLabel();
        co.storeLocal(localEnum);
        co.loadLocal(localEnum);
        co.ifNull(labelNull);
        // not null
        co.loadLocal(localEnum);
        co.invokeVirtual(Type.getType(parameterMapping.getType()), new Method(stringMethodName, "()Ljava/lang/String;"));
        Local localString = co.makeLocal("string", Constants.TYPE_String);
        co.storeLocal(localString);
        co.loadLocal(preparedStatement);
        co.push(indexes[0]);
        if (indexOffset != null) {
            co.loadLocal(indexOffset);
            co.math(MethodGenerator.ADD, Constants.TYPE_int);
        }
        co.loadLocal(localString);
        co.invokeInterface(Constants.TYPE_PreparedStatement, Constants.SIG_setString);
        co.goTo(labelEnd);

        co.mark(labelNull);
        // null
        co.loadLocal(preparedStatement);
        co.push(indexes[0]);
        if (indexOffset != null) {
            co.loadLocal(indexOffset);
            co.math(MethodGenerator.ADD, Constants.TYPE_int);
        }
        co.push(java.sql.Types.VARCHAR);
        co.invokeInterface(Constants.TYPE_PreparedStatement, Constants.SIG_setNull);

        co.mark(labelEnd);
    }

    public void generateRegisterOutputParameters(ResultMapping resultMapping, MethodGenerator co, Local callableStatement,
                                                 int[] indexes) {
        co.loadLocal(callableStatement);
        co.push(indexes[0]);
        co.push(java.sql.Types.VARCHAR);
        co.invokeInterface(Constants.TYPE_CallableStatement, Constants.SIG_registerOutParameter);
    }

    public int getNumberOfColumns() {
        return 1;
    }

    public Set<Class<?>> getTypes() {
        return typeSet;
    }

    /*
     * Delegator object to access protected static methods in QueryObjectFactory
     */
    private static class QueryObjectFactoryDelegator extends QueryObjectFactory {
        static void registerMapper_(Class<?> caller, String type, MappingAdapter adapter) {
            unregisterMapper(caller, type);
            registerMapper(caller, type, adapter);
        }
    }

}
