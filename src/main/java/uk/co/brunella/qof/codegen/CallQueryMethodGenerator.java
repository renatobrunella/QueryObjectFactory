/*
 * Copyright 2007 - 2011 brunella ltd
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
import uk.co.brunella.qof.exception.ValidationException;
import uk.co.brunella.qof.mapping.Mapper;
import uk.co.brunella.qof.mapping.MethodParameterInfo;

import static uk.co.brunella.qof.codegen.Constants.*;

/**
 * Internal - generates the implementation of call query methods (stored procedures and functions).
 */
class CallQueryMethodGenerator {

    static void addCallQueryBody(MethodGenerator co, QueryObjectGenerator generator, Mapper mapper) {
        if (mapper.usesArray()) {
            throw new ValidationException("Array parameters are not allowed for call statements");
        }
        if (mapper.getMethod().getCollectionParameterInfos().length > 0) {
            addCallQueryBodyWithCollection(co, generator, mapper);
        } else {
            addCallQueryBodyNoCollection(co, generator, mapper);
        }
    }

    private static void addCallQueryBodyNoCollection(MethodGenerator co, QueryObjectGenerator generator, Mapper mapper) {
        Local localConnection = co.makeLocal("connection", TYPE_Connection);
        Local localCallableStatement = co.makeLocal("callableStatement", TYPE_CallableStatement);
        Local localException = co.makeLocal("exception", TYPE_Throwable);

        // connection = getConnection();
        EmitUtils.emitGetConnection(co, generator, localConnection);

        // try {
        Block tryBlockConnection = co.beginBlock();

        // ps = connection.prepareCall("{ ? = call xyz (?,?) }");
        co.loadLocal(localConnection);
        co.push(mapper.getSql());
        co.invokeInterface(TYPE_Connection, SIG_prepareCall);
        co.storeLocal(localCallableStatement);

        // try {
        Block tryBlockStatement = co.beginBlock();

        // set the parameters
        ParameterMappingGenerator pmg = new ParameterMappingGenerator(co, localCallableStatement, null, null, null);
        mapper.acceptParameterMappers(pmg);

        // register output parameters
        OutputParameterRegistrationMappingGenerator omg = new OutputParameterRegistrationMappingGenerator(co, localCallableStatement);
        mapper.acceptResultMappers(omg);

        // ps.execute();
        co.loadLocal(localCallableStatement);
        co.invokeInterface(TYPE_CallableStatement, SIG_execute);
        co.pop(); // not interested in result

        Class<?> returnType = mapper.getMethod().getReturnInfo().getType();

        Local localResult = null;

        if (returnType != void.class) {
            localResult = co.makeLocal("result", Type.getType(returnType));
            if (!(mapper.getResults().size() == 1 && mapper.getResults().get(0).usesAtomic())) {
                EmitUtils.createAndStoreNewResultObject(co, mapper, localCallableStatement, localResult);
            }

            // --- get results
            ResultMappingGenerator rmp = new ResultMappingGenerator(co, localCallableStatement, localResult, null, false, null);
            mapper.acceptResultMappers(rmp);
        }

        // finally
        tryBlockStatement.end();
        EmitUtils.emitClose(co, localCallableStatement);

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
        EmitUtils.emitClose(co, localCallableStatement);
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

    private static void addCallQueryBodyWithCollection(MethodGenerator co, QueryObjectGenerator generator, Mapper mapper) {
        if (mapper.getResults() != null && mapper.getResults().size() > 0) {
            throw new ValidationException("No results allowed for call with collection");
        }

        // check for valid return type
        Class<?> returnType = mapper.getMethod().getReturnInfo().getType();
        if (returnType != Void.TYPE) {
            throw new ValidationException("Only void is allowed as return type");
        }
        MethodParameterInfo[] collectionParameterInfos = mapper.getMethod().getCollectionParameterInfos();
        int numParameterCollections = collectionParameterInfos.length;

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
        co.returnValue();
        co.mark(labelNotZero);

        Local localConnection = co.makeLocal("connection", TYPE_Connection);
        Local localCallableStatement = co.makeLocal("callableStatement", TYPE_CallableStatement);
        Local localException = co.makeLocal("exception", TYPE_Throwable);

        // connection = getConnection();
        EmitUtils.emitGetConnection(co, generator, localConnection);

        // try {
        Block tryBlockConnection = co.beginBlock();

        // ps = connection.prepareStatement("select count(*) from person");
        co.loadLocal(localConnection);
        co.push(mapper.getSql());
        co.invokeInterface(TYPE_Connection, SIG_prepareCall);
        co.storeLocal(localCallableStatement);

        // try {
        Block tryBlockStatement = co.beginBlock();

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

        ParameterMappingGenerator pmg = new ParameterMappingGenerator(co, localCallableStatement, localObjects,
                collectionParameterInfos, null);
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

        co.loadLocal(localCallableStatement);
        co.invokeInterface(TYPE_CallableStatement, SIG_addBatch);

        // if (i >= batchSize) {
        // ps.executeBatch();
        // i = 0;
        // }
        co.loadLocal(localCounter);
        co.loadThis();
        co.getField(FIELD_NAME_BATCH_SIZE);
        Label labelAfter = co.newLabel();
        co.ifICmp(MethodGenerator.LT, labelAfter);

        co.loadLocal(localCallableStatement);
        co.invokeInterface(TYPE_CallableStatement, SIG_executeBatch);
        co.pop();
        co.push(0);
        co.storeLocal(localCounter);

        co.mark(labelAfter);

        co.goTo(labelBeginWhile);

        co.mark(labelNoBatching);

        co.loadLocal(localCallableStatement);
        co.invokeInterface(TYPE_CallableStatement, SIG_executeUpdate);
        co.pop();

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

        co.loadLocal(localCallableStatement);
        co.invokeInterface(TYPE_CallableStatement, SIG_executeBatch);
        co.pop();

        co.mark(labelAfter2);

        // finally
        tryBlockStatement.end();
        EmitUtils.emitClose(co, localCallableStatement);

        tryBlockConnection.end();
        EmitUtils.emitUngetConnection(co, generator, localConnection);

        // return result
        co.returnValue();
        // }

        // exception handler
        EmitUtils.emitCatchException(co, tryBlockStatement, null);
        Block tryBlockStatement2 = co.beginBlock();
        co.storeLocal(localException);
        EmitUtils.emitClose(co, localCallableStatement);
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

}
