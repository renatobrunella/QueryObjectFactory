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

import java.io.ByteArrayInputStream;
import java.util.HashSet;
import java.util.Set;

/**
 * Generator mapping adapter for SQL {@code BLOB} data types.
 *
 * <p>It maps {@code BLOB} columns to {@code byte[]} and vice versa.</p>
 *
 * @see java.sql.Blob
 */
public class BlobAdapter implements GeneratorMappingAdapter {

    private static final Type TYPE_ByteArrayInputStream = Type.getType(ByteArrayInputStream.class);
    private static final Type TYPE_Blob = Type.getType(java.sql.Blob.class);
    private static final Type TYPE_BlobReader = Type.getType(BlobReader.class);
    private static final Type TYPE_ByteArray = Type.getType("[B");
    private static final Method SIG_setBinaryStream = new Method("setBinaryStream", "(ILjava/io/InputStream;I)V");
    private static final Method SIG_ConstructorByteArrayInputStream = new Method("<init>", "([B)V");
    private static final Method SIG_getBlob = new Method("getBlob", "(I)Ljava/sql/Blob;");
    private static final Method SIG_getBlobNamed = new Method("getBlob", "(Ljava/lang/String;)Ljava/sql/Blob;");
    private static final Method SIG_readBlob = new Method("readBlob", "(Ljava/sql/Blob;)[B");
    private final static BlobAdapter generator = new BlobAdapter();
    private static Set<Class<?>> typeSet;

    static {
        typeSet = new HashSet<>();
        typeSet.add(byte[].class);
    }

    /**
     * Registers the mapping adapter globally with the default name "blob".
     */
    public static void register() {
        QueryObjectFactoryDelegator.registerMapper_(null, "blob", generator);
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
        co.invokeInterface(result.getType(), SIG_getBlob);
        emitProcessResult(co);
    }

    public void generateFromResultSet(ResultMapping resultMapping, MethodGenerator co, Local resultSet, String[] columns) {
        co.loadLocal(resultSet);
        co.push(columns[0]);
        co.invokeInterface(Constants.TYPE_ResultSet, SIG_getBlobNamed);
        emitProcessResult(co);
    }

    private void emitProcessResult(MethodGenerator co) {
        Local localBlob = co.makeLocal("blob", TYPE_Blob);
        co.storeLocal(localBlob);
        Label labelNull = co.newLabel();
        co.loadLocal(localBlob);
        co.ifNull(labelNull);
        // not null
        co.loadLocal(localBlob);
        co.invokeStatic(TYPE_BlobReader, SIG_readBlob);

        Label labelEnd = co.newLabel();
        co.goTo(labelEnd);

        // null
        co.mark(labelNull);
        co.aconstNull();
        co.mark(labelEnd);
    }

    public void generateToPreparedStatement(ParameterMapping parameterMapping, MethodGenerator co, Local preparedStatement, int[] indexes, Local indexOffset) {
        Local localByteArray = co.makeLocal("byteArray", TYPE_ByteArray);
        Label labelNull = co.newLabel();
        Label labelEnd = co.newLabel();
        co.storeLocal(localByteArray);
        co.loadLocal(localByteArray);
        co.ifNull(labelNull);
        // not null
        co.loadLocal(preparedStatement);
        co.push(indexes[0]);
        if (indexOffset != null) {
            co.loadLocal(indexOffset);
            co.math(MethodGenerator.ADD, Constants.TYPE_int);
        }
        co.newInstance(TYPE_ByteArrayInputStream);
        co.dup();
        co.loadLocal(localByteArray);
        co.invokeConstructor(TYPE_ByteArrayInputStream, SIG_ConstructorByteArrayInputStream);
        co.loadLocal(localByteArray);
        co.arrayLength();
        co.invokeInterface(Constants.TYPE_PreparedStatement, SIG_setBinaryStream);
        co.goTo(labelEnd);

        co.mark(labelNull);
        // null
        co.loadLocal(preparedStatement);
        co.push(indexes[0]);
        if (indexOffset != null) {
            co.loadLocal(indexOffset);
            co.math(MethodGenerator.ADD, Constants.TYPE_int);
        }
        co.push(java.sql.Types.BLOB);
        co.invokeInterface(Constants.TYPE_PreparedStatement, Constants.SIG_setNull);

        co.mark(labelEnd);
    }

    public int getNumberOfColumns() {
        return 1;
    }

    public Set<Class<?>> getTypes() {
        return typeSet;
    }

    public void generateRegisterOutputParameters(ResultMapping resultMapping, MethodGenerator co, Local callableStatement,
                                                 int[] indexes) {
        co.loadLocal(callableStatement);
        co.push(indexes[0]);
        co.push(java.sql.Types.BLOB);
        co.invokeInterface(Constants.TYPE_CallableStatement, Constants.SIG_registerOutParameter);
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
