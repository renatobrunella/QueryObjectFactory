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

import org.objectweb.asm.commons.Method;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import uk.co.brunella.qof.ParameterReplacer;
import uk.co.brunella.qof.exception.ValidationException;
import uk.co.brunella.qof.mapping.Mapper;
import uk.co.brunella.qof.mapping.MethodParameterInfo;
import uk.co.brunella.qof.mapping.ParameterMapping;
import uk.co.brunella.qof.mapping.QueryType;

import java.util.List;

import static uk.co.brunella.qof.codegen.Constants.*;

/**
 * Internal - generates the implementation of insert, update and delete query methods.
 */
public class InsertUpdateDeleteQueryMethodGenerator {

    public static void addInsertUpdateDeleteQueryBody(MethodGenerator co, QueryObjectGenerator generator, Mapper mapper) {
        if (mapper.getQueryType() == QueryType.INSERT && mapper.usesArray()) {
            throw new ValidationException("Array parameters are not allowed for insert statements");
        }
        if (mapper.getMethod().getCollectionParameterInfos().length > 0) {
            addInsertUpdateDeleteQueryBodyWithCollection(co, generator, mapper);
        } else {
            addInsertUpdateDeleteQueryBodyNoCollection(co, generator, mapper);
        }
    }

    private static void addInsertUpdateDeleteQueryBodyNoCollection(MethodGenerator co, QueryObjectGenerator generator, Mapper mapper) {
        Local localConnection = co.makeLocal("connection", TYPE_Connection);
        Local localPreparedStatement = co.makeLocal("preparedStatement", TYPE_PreparedStatement);
        Local localException = co.makeLocal("exception", TYPE_Throwable);

        // check for valid return type
        Class<?> returnType = mapper.getMethod().getReturnInfo().getType();
        if (returnType != Integer.TYPE && returnType != Void.TYPE) {
            throw new ValidationException("Only int or void is allowed as return type");
        }

        // connection = getConnection();
        EmitUtils.emitGetConnection(co, generator, localConnection);

        // try {
        Block tryBlockConnection = co.beginBlock();

        // ps = connection.prepareStatement("select count(*) from person");
        co.loadLocal(localConnection);
        pushSql(co, mapper, mapper.getSql());
        co.invokeInterface(TYPE_Connection, SIG_prepareStatement);
        co.storeLocal(localPreparedStatement);

        // try {
        Block tryBlockStatement = co.beginBlock();

        Local localParameterIndexOffset = null;
        if (mapper.usesArray()) {
            localParameterIndexOffset = co.makeLocal("parameterIndexOffset", TYPE_int);
            co.push(0);
            co.storeLocal(localParameterIndexOffset);
        }

        ParameterMappingGenerator pmg = new ParameterMappingGenerator(co, localPreparedStatement, null, null, localParameterIndexOffset);
        mapper.acceptParameterMappers(pmg);

        // ps.executeUpdate();
        co.loadLocal(localPreparedStatement);
        co.invokeInterface(TYPE_PreparedStatement, SIG_executeUpdate);
        Local localResult = null;
        if (returnType == Integer.TYPE) {
            localResult = co.makeLocal("result", TYPE_int);
            co.storeLocal(localResult);
        } else {
            co.pop();
        }

        // finally
        tryBlockStatement.end();
        EmitUtils.emitClose(co, localPreparedStatement);

        tryBlockConnection.end();
        EmitUtils.emitUngetConnection(co, generator, localConnection);

        // return result
        if (localResult != null) {
            co.loadLocal(localResult);
        }
        co.returnValue();
        // }

        // exception handler
        EmitUtils.emitCatchException(co, tryBlockStatement, null);
        Block tryBlockStatement2 = co.beginBlock();
        co.storeLocal(localException);
        EmitUtils.emitClose(co, localPreparedStatement);
        co.loadLocal(localException);
        co.throwException();
        tryBlockStatement2.end();

        EmitUtils.emitCatchException(co, tryBlockConnection, null);
        EmitUtils.emitCatchException(co, tryBlockStatement2, null);
        co.storeLocal(localException);
        EmitUtils.emitUngetConnection(co, generator, localConnection);
        co.loadLocal(localException);
        co.throwException();
    }

    private static void addInsertUpdateDeleteQueryBodyWithCollection(MethodGenerator co, QueryObjectGenerator generator, Mapper mapper) {
        MethodParameterInfo[] collectionParameterInfos = mapper.getMethod().getCollectionParameterInfos();
        int numParameterCollections = collectionParameterInfos.length;


        // check for valid return type
        Class<?> returnType = mapper.getMethod().getReturnInfo().getType();
        if (!(returnType == Void.TYPE)
                && !(returnType.isArray() && returnType.getComponentType() == Integer.TYPE)) {
            throw new ValidationException("Only int[] or void is allowed as return type");
        }

        // check for different sizes
        if (numParameterCollections > 1) {
            Label labelException = co.newLabel();
            Label labelNoException = co.newLabel();

            for (int i = 0; i < numParameterCollections - 1; i++) {
                co.loadArg(collectionParameterInfos[i].getIndex());
                co.invokeInterface(TYPE_Collection, SIG_size);
                co.loadArg(collectionParameterInfos[i + 1].getIndex());
                co.invokeInterface(TYPE_Collection, SIG_size);
                co.ifICmp(MethodGenerator.NE, labelException);
            }
            co.goTo(labelNoException);

            co.mark(labelException);
            co.throwException(TYPE_SQLException, EXCEPTION_COLLECTIONS_DIFFERENT_SIZE);

            co.mark(labelNoException);
        }

        // if (parameter.size() == 0) return;
        co.loadArg(collectionParameterInfos[0].getIndex());
        co.invokeInterface(TYPE_Collection, SIG_size);
        Label labelNotZero = co.newLabel();
        co.ifZCmp(MethodGenerator.NE, labelNotZero);
        if (returnType.isArray()) {
            // push new int[0]
            co.push(0);
            co.newArray(TYPE_int);
        }
        co.returnValue();
        co.mark(labelNotZero);

        Local localConnection = co.makeLocal("connection", TYPE_Connection);
        Local localPreparedStatement = co.makeLocal("preparedStatement", TYPE_PreparedStatement);
        Local localException = co.makeLocal("exception", TYPE_Throwable);

        // connection = getConnection();
        EmitUtils.emitGetConnection(co, generator, localConnection);

        // try {
        Block tryBlockConnection = co.beginBlock();

        // ps = connection.prepareStatement("select count(*) from person");
        co.loadLocal(localConnection);
        pushSql(co, mapper, mapper.getSql());
        co.invokeInterface(TYPE_Connection, SIG_prepareStatement);
        co.storeLocal(localPreparedStatement);

        // try {
        Block tryBlockStatement = co.beginBlock();

        Local localResult = null;
        Local localPartResult = null;
        Local localIndex = null;

        if (returnType.isArray()) {
            // result = new int[collection.size()];
            localResult = co.makeLocal("result", TYPE_intArray);
            localPartResult = co.makeLocal("partResult", TYPE_intArray);
            co.loadArg(collectionParameterInfos[0].getIndex());
            co.invokeInterface(TYPE_Collection, SIG_size);
            co.newArray(TYPE_int);
            co.storeLocal(localResult);
            // int index = 0;
            localIndex = co.makeLocal("index", TYPE_int);
            co.push(0);
            co.storeLocal(localIndex);
        }

        // start the loop
        // Iterator<Person> iter = list.iterator();
        // int i = 0;
        // while (iter.hasNext()) {
        // Person person = iter.next();
        // i++;
        Local localCounter = co.makeLocal("counter", TYPE_int);
        co.push(0);
        co.storeLocal(localCounter);

        Local[] localIterators = new Local[numParameterCollections];
        Local[] localObjects = new Local[numParameterCollections];
        for (int i = 0; i < numParameterCollections; i++) {
            localIterators[i] = co.makeLocal("iterator" + i, TYPE_Iterator);
            co.loadArg(collectionParameterInfos[i].getIndex());
            co.invokeInterface(TYPE_Collection, SIG_iterator);
            co.storeLocal(localIterators[i]);

            localObjects[i] = co.makeLocal("element" + i, Type.getType(collectionParameterInfos[i].getCollectionElementType()));
        }

        // while
        Label labelBeginWhile = co.newLabel();
        Label labelEndWhile = co.newLabel();
        co.mark(labelBeginWhile);
        co.loadLocal(localIterators[0]);
        co.invokeInterface(TYPE_Iterator, SIG_hasNext);
        co.ifZCmp(MethodGenerator.EQ, labelEndWhile);

        for (int i = 0; i < numParameterCollections; i++) {
            co.loadLocal(localIterators[i]);
            co.invokeInterface(TYPE_Iterator, SIG_iterator_next);
            co.checkCast(Type.getType(collectionParameterInfos[i].getCollectionElementType()));
            co.storeLocal(localObjects[i]);
        }
        co.iinc(localCounter, 1);

        Local localParameterIndexOffset = null;
        if (mapper.usesArray()) {
            localParameterIndexOffset = co.makeLocal("parameterIndexOffset", TYPE_int);
            co.push(0);
            co.storeLocal(localParameterIndexOffset);
        }

        ParameterMappingGenerator pmg = new ParameterMappingGenerator(co, localPreparedStatement, localObjects,
                collectionParameterInfos, localParameterIndexOffset);
        mapper.acceptParameterMappers(pmg);

        // if (batchSize > 0) {
        // ps.addBatch();
        // if (i >= batchSize) {
        // ps.executeBatch();
        // i = 0;
        // }
        // } else {
        // ps.execute();
        // }
        co.loadThis();
        co.getField(FIELD_NAME_BATCH_SIZE);
        Label labelNoBatching = co.newLabel();
        co.ifZCmp(MethodGenerator.LE, labelNoBatching);

        co.loadLocal(localPreparedStatement);
        co.invokeInterface(TYPE_PreparedStatement, SIG_addBatch);

        // if (i >= batchSize) {
        // ps.executeBatch();
        // i = 0;
        // }
        co.loadLocal(localCounter);
        co.loadThis();
        co.getField(FIELD_NAME_BATCH_SIZE);
        Label labelAfter = co.newLabel();
        co.ifICmp(MethodGenerator.LT, labelAfter);

        co.loadLocal(localPreparedStatement);
        co.invokeInterface(TYPE_PreparedStatement, SIG_executeBatch);
        if (returnType.isArray()) {
            co.storeLocal(localPartResult);
            // System.arraycopy(partResult, 0, result, index, partResult.length);
            co.loadLocal(localPartResult);
            co.push(0);
            co.loadLocal(localResult);
            co.loadLocal(localIndex);
            co.loadLocal(localPartResult);
            co.arrayLength();
            co.invokeStatic(TYPE_System, SIG_arraycopy);

            // index += partResult.length;
            co.loadLocal(localIndex);
            co.loadLocal(localPartResult);
            co.arrayLength();
            co.math(MethodGenerator.ADD, TYPE_int);
            co.storeLocal(localIndex);

        } else {
            co.pop();
        }
        co.push(0);
        co.storeLocal(localCounter);

        co.mark(labelAfter);

        co.goTo(labelBeginWhile);

        co.mark(labelNoBatching);

        if (returnType.isArray()) {
            // result[index++] = ps.executeUpdate();
            co.loadLocal(localResult);
            co.loadLocal(localIndex);
            co.iinc(localIndex, 1);
            co.loadLocal(localPreparedStatement);
            co.invokeInterface(TYPE_PreparedStatement, SIG_executeUpdate);
            co.arrayStore(TYPE_int);
        } else {
            co.loadLocal(localPreparedStatement);
            co.invokeInterface(TYPE_PreparedStatement, SIG_executeUpdate);
            co.pop();
        }

        co.goTo(labelBeginWhile);

        co.mark(labelEndWhile);

        // if (batchSize > 0 && i > 0) {
        // ps.executeBatch();
        // }
        Label labelAfter2 = co.newLabel();
        co.loadLocal(localCounter);
        co.ifZCmp(MethodGenerator.LE, labelAfter2);
        co.loadThis();
        co.getField(FIELD_NAME_BATCH_SIZE);
        co.ifZCmp(MethodGenerator.LE, labelAfter2);

        co.loadLocal(localPreparedStatement);
        co.invokeInterface(TYPE_PreparedStatement, SIG_executeBatch);
        if (returnType.isArray()) {
            co.storeLocal(localPartResult);
            // System.arraycopy(partResult, 0, result, index, partResult.length);
            co.loadLocal(localPartResult);
            co.push(0);
            co.loadLocal(localResult);
            co.loadLocal(localIndex);
            co.loadLocal(localPartResult);
            co.arrayLength();
            co.invokeStatic(TYPE_System, SIG_arraycopy);
        } else {
            co.pop();
        }

        co.mark(labelAfter2);

        // finally
        tryBlockStatement.end();
        EmitUtils.emitClose(co, localPreparedStatement);

        tryBlockConnection.end();
        EmitUtils.emitUngetConnection(co, generator, localConnection);

        // return result
        if (returnType.isArray()) {
            co.loadLocal(localResult);
        }
        co.returnValue();
        // }

        // exception handler
        EmitUtils.emitCatchException(co, tryBlockStatement, null);
        Block tryBlockStatement2 = co.beginBlock();
        co.storeLocal(localException);
        EmitUtils.emitClose(co, localPreparedStatement);
        co.loadLocal(localException);
        co.throwException();
        tryBlockStatement2.end();

        EmitUtils.emitCatchException(co, tryBlockConnection, null);
        EmitUtils.emitCatchException(co, tryBlockStatement2, null);
        co.storeLocal(localException);
        EmitUtils.emitUngetConnection(co, generator, localConnection);
        co.loadLocal(localException);
        co.throwException();
    }

    private static void pushSql(MethodGenerator co, Mapper mapper, String sql) {
        if (mapper.usesArray()) {
            co.push(sql);
            List<ParameterMapping> mappings = mapper.getParameters();
            for (int i = mappings.size() - 1; i >= 0; i--) {
                ParameterMapping mapping = mappings.get(i);
                if (mapping.usesArray()) {
                    co.push(mapping.getSqlIndexes()[0]); // index
                    co.loadArg(mapping.getIndex());
                    co.arrayLength(); // numArgs
                    if (mapping.getParameterSeparator() == null) {
                        co.push(",");
                    } else {
                        co.push(mapping.getParameterSeparator());
                    }
                    co.invokeStatic(Type.getType(ParameterReplacer.class),
                            new Method("replace", "(Ljava/lang/String;IILjava/lang/String;)Ljava/lang/String;"));
                }
            }
        } else {
            co.push(sql);
        }
    }

}
