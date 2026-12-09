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

import java.io.StringReader;
import java.util.HashSet;
import java.util.Set;

/**
 * Generator mapping adapter for SQL {@code CLOB} data types.
 *
 * <p>It maps {@code CLOB} columns to {@code String} and vice versa.</p>
 *
 * @see java.sql.Clob
 */
public class ClobAdapter implements GeneratorMappingAdapter {

    private static final Type TYPE_StringReader = Type.getType(StringReader.class);
    private static final Type TYPE_Clob = Type.getType(java.sql.Clob.class);
    private static final Type TYPE_ClobReader = Type.getType(ClobReader.class);
    private static final Method SIG_setCharacterStream = new Method("setCharacterStream", "(ILjava/io/Reader;I)V");
    private static final Method SIG_ConstructorStringReader = new Method("<init>", "(Ljava/lang/String;)V");
    private static final Method SIG_getClob = new Method("getClob", "(I)Ljava/sql/Clob;");
    private static final Method SIG_getClobNamed = new Method("getClob", "(Ljava/lang/String;)Ljava/sql/Clob;");
    private static final Method SIG_readClob = new Method("readClob", "(Ljava/sql/Clob;)Ljava/lang/String;");
    private final static ClobAdapter generator = new ClobAdapter();
    private static Set<Class<?>> typeSet;

    static {
        typeSet = new HashSet<>();
        typeSet.add(String.class);
    }

    /**
     * Registers the mapping adapter globally with the default name "clob".
     */
    public static void register() {
        QueryObjectFactoryDelegator.registerMapper_(null, "clob", generator);
    }

    /**
     * Registers the mapping adapter with the given name for the class loader of the calling class.
     *
     * @param typeName the type name to use in parameter and result definitions
     */
    public static void register(String typeName) {
        Class<?> caller = CallStackIntrospector.getCaller();
        QueryObjectFactoryDelegator.registerMapper_(caller, typeName, generator);
    }

    public void generateFromResult(ResultMapping resultMapping, MethodGenerator co, Local result, int[] indexes) {
        co.loadLocal(result);
        co.push(indexes[0]);
        co.invokeInterface(result.getType(), SIG_getClob);
        emitProcessResult(co);
    }

    public void generateFromResultSet(ResultMapping resultMapping, MethodGenerator co, Local resultSet, String[] columns) {
        co.loadLocal(resultSet);
        co.push(columns[0]);
        co.invokeInterface(Constants.TYPE_ResultSet, SIG_getClobNamed);
        emitProcessResult(co);
    }

    private void emitProcessResult(MethodGenerator co) {
        Local localClob = co.makeLocal("clob", TYPE_Clob);
        co.storeLocal(localClob);
        Label labelNull = co.newLabel();
        co.loadLocal(localClob);
        co.ifNull(labelNull);
        // not null
        co.loadLocal(localClob);
        co.invokeStatic(TYPE_ClobReader, SIG_readClob);

        Label labelEnd = co.newLabel();
        co.goTo(labelEnd);

        // null
        co.mark(labelNull);
        co.aconstNull();
        co.mark(labelEnd);
    }

    public void generateToPreparedStatement(ParameterMapping parameterMapping, MethodGenerator co, Local preparedStatement, int[] indexes, Local indexOffset) {
        Local localString = co.makeLocal("string", Constants.TYPE_String);
        Label labelNull = co.newLabel();
        Label labelEnd = co.newLabel();
        co.storeLocal(localString);
        co.loadLocal(localString);
        co.ifNull(labelNull);
        // not null
        co.loadLocal(preparedStatement);
        co.push(indexes[0]);
        if (indexOffset != null) {
            co.loadLocal(indexOffset);
            co.math(MethodGenerator.ADD, Constants.TYPE_int);
        }
        co.newInstance(TYPE_StringReader);
        co.dup();
        co.loadLocal(localString);
        co.invokeConstructor(TYPE_StringReader, SIG_ConstructorStringReader);
        co.loadLocal(localString);
        co.invokeVirtual(Constants.TYPE_String, Constants.SIG_length);
        co.invokeInterface(Constants.TYPE_PreparedStatement, SIG_setCharacterStream);
        co.goTo(labelEnd);

        co.mark(labelNull);
        // null
        co.loadLocal(preparedStatement);
        co.push(indexes[0]);
        if (indexOffset != null) {
            co.loadLocal(indexOffset);
            co.math(MethodGenerator.ADD, Constants.TYPE_int);
        }
        co.push(java.sql.Types.CLOB);
        co.invokeInterface(Constants.TYPE_PreparedStatement, Constants.SIG_setNull);

        co.mark(labelEnd);
    }

    public void generateRegisterOutputParameters(ResultMapping resultMapping, MethodGenerator co, Local callableStatement,
                                                 int[] indexes) {
        co.loadLocal(callableStatement);
        co.push(indexes[0]);
        co.push(java.sql.Types.CLOB);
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
