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

import org.objectweb.asm.commons.Method;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import uk.co.brunella.qof.ParameterReplacer;
import uk.co.brunella.qof.customizer.Customizer;
import uk.co.brunella.qof.dialect.SQLDialect;
import uk.co.brunella.qof.exception.ValidationException;
import uk.co.brunella.qof.mapping.Mapper;
import uk.co.brunella.qof.mapping.ParameterMapping;
import uk.co.brunella.qof.mapping.ResultMapping;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static uk.co.brunella.qof.codegen.Constants.*;

/**
 * Internal - generates the implementation of select query methods.
 */
public class SelectQueryMethodGenerator {

    public static void addSelectQueryBody(MethodGenerator co, QueryObjectGenerator generator, Mapper mapper) {
        if (mapper.getResults() == null || mapper.getResults().size() == 0) {
            throw new ValidationException("No result mappers defined");
        }
        ResultMapping resultMapping = mapper.getResults().get(0);
        if (resultMapping.usesCollection()) {
            // check collection is List
            if (!Collection.class.isAssignableFrom(resultMapping.getCollectionType())
                    && !Map.class.isAssignableFrom(resultMapping.getCollectionType())) {
                throw new ValidationException("Return collection type must be of type Collection or Map");
            }
            addSelectQueryBodyWithCollection(co, generator, mapper);
        } else {
            addSelectQueryBodyNoCollection(co, generator, mapper);
        }
    }

    private static void addSelectQueryBodyNoCollection(MethodGenerator co, QueryObjectGenerator generator, Mapper mapper) {
        Local localConnection = co.makeLocal("connection", TYPE_Connection);
        Local localPreparedStatement = co.makeLocal("preparedStatement", TYPE_PreparedStatement);
        Local localResultSet = co.makeLocal("resultSet", TYPE_ResultSet);
        Local localException = co.makeLocal("exception", TYPE_Throwable);

        // ResultSet rs = null;
        co.aconstNull();
        co.storeLocal(localResultSet);

        // connection = getConnection();
        EmitUtils.emitGetConnection(co, generator, localConnection);

        // try {
        Block tryBlockConnection = co.beginBlock();

        // ps = connection.prepareStatement(sql);
        co.loadLocal(localConnection);
        co.push(mapper.getSql());
        co.invokeInterface(TYPE_Connection, SIG_prepareStatement);
        co.storeLocal(localPreparedStatement);

        // try {
        Block tryBlockStatement = co.beginBlock();

        // set fetch size to two as we do not expect more than one row
        // ps.setFetchSize(2);
        co.loadLocal(localPreparedStatement);
        co.push(2);
        co.invokeInterface(TYPE_PreparedStatement, SIG_setFetchSize);

        ParameterMappingGenerator pmg = new ParameterMappingGenerator(co, localPreparedStatement, null, null, null);
        mapper.acceptParameterMappers(pmg);

        // ps.executeQuery();
        co.loadLocal(localPreparedStatement);
        co.invokeInterface(TYPE_PreparedStatement, SIG_executeQuery);
        co.storeLocal(localResultSet);

        // try {
        Block tryBlockResultSet = co.beginBlock();

        Class<?> returnType = mapper.getMethod().getReturnInfo().getType();

        Label labelThrowNoResult = null;
        Label labelThrowMoreThanOneResult = co.newLabel();
        Label labelFinally = co.newLabel();

        if (returnType.isPrimitive()) {
            labelThrowNoResult = co.newLabel();
        }

        Local localResult;

        localResult = co.makeLocal("result", Type.getType(returnType));
        if (!returnType.isPrimitive()) {
            co.aconstNull();
            co.storeLocal(localResult);
        }
        // if (rs.next()) {
        co.loadLocal(localResultSet);
        co.invokeInterface(TYPE_ResultSet, SIG_next);
        if (returnType.isPrimitive()) {
            co.ifZCmp(MethodGenerator.EQ, labelThrowNoResult);
        } else {
            co.ifZCmp(MethodGenerator.EQ, labelFinally);
        }

        if (!(mapper.getResults().size() == 1 && mapper.getResults().get(0).usesAtomic())) {
            EmitUtils.createAndStoreNewResultObject(co, mapper, localResultSet, localResult);
        }

        // --- get results
        ResultMappingGenerator rmp = new ResultMappingGenerator(co, localResultSet, localResult, null, false, null);
        mapper.acceptResultMappers(rmp);

        // if (rs.next()) {
        co.loadLocal(localResultSet);
        co.invokeInterface(TYPE_ResultSet, SIG_next);
        co.ifZCmp(MethodGenerator.NE, labelThrowMoreThanOneResult);
        co.goTo(labelFinally);

        co.mark(labelThrowMoreThanOneResult);
        // throw new SQLException("More than one result in result set");
        co.throwException(TYPE_SQLException, EXCEPTION_MORE_THAN_ONE_RESULT);

        if (returnType.isPrimitive()) {
            // throw new SQLException("Empty result set returned");
            co.mark(labelThrowNoResult);
            co.throwException(TYPE_SQLException, EXCEPTION_EMPTY_RESULT);
        }

        // finally blocks
        co.mark(labelFinally);

        tryBlockResultSet.end();
        EmitUtils.emitClose(co, localResultSet);

        tryBlockStatement.end();
        EmitUtils.emitClose(co, localPreparedStatement);

        tryBlockConnection.end();
        EmitUtils.emitUngetConnection(co, generator, localConnection);

        // return result
        co.loadLocal(localResult);
        co.returnValue();
        // }

        // exception handlers
        EmitUtils.emitCatchException(co, tryBlockResultSet, null);
        Block tryBlockResultSet2 = co.beginBlock();
        Block tryBlockStatement2 = co.beginBlock();
        co.storeLocal(localException);
        EmitUtils.emitClose(co, localResultSet);
        co.loadLocal(localException);
        co.throwException();
        tryBlockResultSet2.end();

        EmitUtils.emitCatchException(co, tryBlockStatement, null);
        EmitUtils.emitCatchException(co, tryBlockResultSet2, null);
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

    private static void addSelectQueryBodyWithCollection(MethodGenerator co, QueryObjectGenerator generator, Mapper mapper) {
        Local localConnection = co.makeLocal("connection", TYPE_Connection);
        Local localPreparedStatement = co.makeLocal("preparedStatement", TYPE_PreparedStatement);
        Local localResultSet = co.makeLocal("resultSet", TYPE_ResultSet);
        Local localResultCollection = co.makeLocal("resultCollection", TYPE_Collection);
        Local localException = co.makeLocal("exception", TYPE_Throwable);
        Local localMapKey;
        boolean usesMap = false;
        Block tryBlockConnection;
        Block tryBlockStatement;
        Block tryBlockResultSet;

        SQLDialect sqlDialect = generator.getSqlDialect();
        boolean implementPaging = generator.getImplementPaging();
        Customizer customizer = generator.getCustomizer();

        Class<?> resultMapKeyType = mapper.getMethod().getReturnInfo().getMapKeyType();
        if (resultMapKeyType == null) {
            localMapKey = null;
        } else {
            localMapKey = co.makeLocal("mapKey", Type.getType(resultMapKeyType));
        }

        // ResultSet rs = null;
        co.aconstNull();
        co.storeLocal(localResultSet);
        // list = new ArrayList();
        Type collectionType;
        // is there a user specified collection class?
        ResultMapping result = mapper.getResults().size() > 0 ? mapper.getResults().get(0) : null;
        int collectionInitialCapacity = result.getInitialCollectionCapacity();
        if (result.getCollectionClass() != null) {
            collectionType = Type.getType(result.getCollectionClass());
            usesMap = Map.class.isAssignableFrom(result.getCollectionClass());
        } else {
            Class<?> resultCollectionType = mapper.getMethod().getReturnInfo().getCollectionType();
            if (resultCollectionType == List.class) {
                collectionType = customizer.getListType();
            } else if (resultCollectionType == Set.class) {
                collectionType = customizer.getSetType();
            } else if (resultCollectionType == Map.class) {
                usesMap = true;
                collectionType = customizer.getMapType();
            } else {
                throw new ValidationException("Collection type " + resultCollectionType + " is not allowed");
            }
        }
        co.newInstance(collectionType);
        co.dup();
        if (collectionInitialCapacity == 0) {
            co.invokeConstructor(collectionType);
        } else {
            co.push(collectionInitialCapacity);
            co.invokeConstructor(collectionType, SIG_Constructor_int);
        }
        co.storeLocal(localResultCollection);

        Local localParameterIndexOffset = null;
        if (mapper.usesArray() ||
                (implementPaging && sqlDialect.limitParametersBeforeQueryParameters())) {
            localParameterIndexOffset = co.makeLocal("parameterIndexOffset", TYPE_int);
        }
        if (mapper.usesArray()) {
            co.push(0);
            co.storeLocal(localParameterIndexOffset);
        }

        Local localPagingMode = null;
        Local localEffectiveMaxResults = null;
        if (implementPaging) {
            // pagingMode = firstResult != 0 ? PAGING_LIMIT_OFFSET : (maxResults != 0 ? PAGING_LIMIT : PAGING_NONE);
            localPagingMode = co.makeLocal("pagingMode", TYPE_int);
            Label labelNoFirstResult = co.newLabel();
            Label labelNoMaxResults = co.newLabel();
            Label labelStoreMode = co.newLabel();
            co.loadThis();
            co.getField(FIELD_NAME_FIRST_RESULT);
            co.ifZCmp(MethodGenerator.EQ, labelNoFirstResult);
            co.push(PAGING_LIMIT_OFFSET);
            co.goTo(labelStoreMode);
            co.mark(labelNoFirstResult);
            co.loadThis();
            co.getField(FIELD_NAME_MAX_RESULTS);
            co.ifZCmp(MethodGenerator.EQ, labelNoMaxResults);
            co.push(PAGING_LIMIT);
            co.goTo(labelStoreMode);
            co.mark(labelNoMaxResults);
            co.push(PAGING_NONE);
            co.mark(labelStoreMode);
            co.storeLocal(localPagingMode);

            // maxResults 0 with an offset means no limit: int effectiveMaxResults = maxResults != 0 ? maxResults
            // : Integer.MAX_VALUE - firstResult (subtracting the offset avoids an overflow for limitAddOffset)
            localEffectiveMaxResults = co.makeLocal("effectiveMaxResults", TYPE_int);
            Label labelMaxResultsSet = co.newLabel();
            Label labelMaxResultsZero = co.newLabel();
            co.loadThis();
            co.getField(FIELD_NAME_MAX_RESULTS);
            co.ifZCmp(MethodGenerator.EQ, labelMaxResultsZero);
            co.loadThis();
            co.getField(FIELD_NAME_MAX_RESULTS);
            co.storeLocal(localEffectiveMaxResults);
            co.goTo(labelMaxResultsSet);
            co.mark(labelMaxResultsZero);
            co.push(Integer.MAX_VALUE);
            co.loadThis();
            co.getField(FIELD_NAME_FIRST_RESULT);
            co.math(MethodGenerator.SUB, TYPE_int);
            co.storeLocal(localEffectiveMaxResults);
            co.mark(labelMaxResultsSet);
        }

        // connection = getConnection();
        EmitUtils.emitGetConnection(co, generator, localConnection);

        // try {
        tryBlockConnection = co.beginBlock();

        if (implementPaging) {
            // ps = connection.prepareStatement(sql for paging mode);
            String sql = mapper.getSql();
            Label labelLimit = co.newLabel();
            Label labelLimitOffset = co.newLabel();
            Label labelPrepared = co.newLabel();
            emitJumpOnPagingMode(co, localPagingMode, labelLimit, labelLimitOffset);
            emitPrepareStatement(co, mapper, localConnection, localPreparedStatement, sql);
            co.goTo(labelPrepared);
            co.mark(labelLimit);
            emitPrepareStatement(co, mapper, localConnection, localPreparedStatement, sqlDialect.getLimitString(sql, false));
            co.goTo(labelPrepared);
            co.mark(labelLimitOffset);
            emitPrepareStatement(co, mapper, localConnection, localPreparedStatement, sqlDialect.getLimitString(sql, true));
            co.mark(labelPrepared);
        } else {
            // ps = connection.prepareStatement(sql);
            emitPrepareStatement(co, mapper, localConnection, localPreparedStatement, mapper.getSql());
        }

        // try {
        tryBlockStatement = co.beginBlock();

        if (implementPaging) {
            // set limit and offset parameters
            Label labelLimit = co.newLabel();
            Label labelLimitOffset = co.newLabel();
            Label labelParametersSet = co.newLabel();
            emitJumpOnPagingMode(co, localPagingMode, labelLimit, labelLimitOffset);
            if (sqlDialect.limitParametersBeforeQueryParameters()) {
                co.push(0);
                co.storeLocal(localParameterIndexOffset);
            }
            co.goTo(labelParametersSet);

            co.mark(labelLimit);

            if (sqlDialect.limitParametersBeforeQueryParameters()) {
                co.push(1);
                co.storeLocal(localParameterIndexOffset);

                co.loadLocal(localPreparedStatement);
                co.push(1);
                co.loadLocal(localEffectiveMaxResults);
                co.invokeInterface(TYPE_PreparedStatement, SIG_setInt);

            } else {
                co.loadLocal(localPreparedStatement);
                co.push(1 + mapper.getMaxParameterSqlIndex());
                co.loadLocal(localEffectiveMaxResults);
                co.invokeInterface(TYPE_PreparedStatement, SIG_setInt);
            }
            co.goTo(labelParametersSet);

            co.mark(labelLimitOffset);

            if (sqlDialect.limitParametersBeforeQueryParameters()) {
                co.push(2);
                co.storeLocal(localParameterIndexOffset);

                if (sqlDialect.limitOffsetFirst()) {
                    co.loadLocal(localPreparedStatement);
                    co.push(1);
                    co.loadThis();
                    co.getField(FIELD_NAME_FIRST_RESULT);
                    co.invokeInterface(TYPE_PreparedStatement, SIG_setInt);

                    co.loadLocal(localPreparedStatement);
                    co.push(2);
                    if (sqlDialect.limitAddOffset()) {
                        co.loadThis();
                        co.getField(FIELD_NAME_FIRST_RESULT);
                        co.loadLocal(localEffectiveMaxResults);
                        co.math(MethodGenerator.ADD, TYPE_int);
                    } else {
                        co.loadLocal(localEffectiveMaxResults);
                    }
                    co.invokeInterface(TYPE_PreparedStatement, SIG_setInt);
                } else {
                    co.loadLocal(localPreparedStatement);
                    co.push(1);
                    if (sqlDialect.limitAddOffset()) {
                        co.loadThis();
                        co.getField(FIELD_NAME_FIRST_RESULT);
                        co.loadLocal(localEffectiveMaxResults);
                        co.math(MethodGenerator.ADD, TYPE_int);
                    } else {
                        co.loadLocal(localEffectiveMaxResults);
                    }
                    co.invokeInterface(TYPE_PreparedStatement, SIG_setInt);

                    co.loadLocal(localPreparedStatement);
                    co.push(2);
                    co.loadThis();
                    co.getField(FIELD_NAME_FIRST_RESULT);
                    co.invokeInterface(TYPE_PreparedStatement, SIG_setInt);
                }
            } else {
                if (sqlDialect.limitOffsetFirst()) {
                    co.loadLocal(localPreparedStatement);
                    co.push(1 + mapper.getMaxParameterSqlIndex());
                    co.loadThis();
                    co.getField(FIELD_NAME_FIRST_RESULT);
                    co.invokeInterface(TYPE_PreparedStatement, SIG_setInt);

                    if (sqlDialect.limitAddOffset()) {
                        co.loadLocal(localPreparedStatement);
                        co.push(2 + mapper.getMaxParameterSqlIndex());
                        co.loadThis();
                        co.getField(FIELD_NAME_FIRST_RESULT);
                        co.loadLocal(localEffectiveMaxResults);
                        co.math(MethodGenerator.ADD, TYPE_int);
                    } else {
                        co.loadLocal(localPreparedStatement);
                        co.push(2 + mapper.getMaxParameterSqlIndex());
                        co.loadLocal(localEffectiveMaxResults);
                    }
                    co.invokeInterface(TYPE_PreparedStatement, SIG_setInt);
                } else {
                    if (sqlDialect.limitAddOffset()) {
                        co.loadLocal(localPreparedStatement);
                        co.push(1 + mapper.getMaxParameterSqlIndex());
                        co.loadThis();
                        co.getField(FIELD_NAME_FIRST_RESULT);
                        co.loadLocal(localEffectiveMaxResults);
                        co.math(MethodGenerator.ADD, TYPE_int);
                    } else {
                        co.loadLocal(localPreparedStatement);
                        co.push(1 + mapper.getMaxParameterSqlIndex());
                        co.loadLocal(localEffectiveMaxResults);
                    }
                    co.invokeInterface(TYPE_PreparedStatement, SIG_setInt);

                    co.loadLocal(localPreparedStatement);
                    co.push(2 + mapper.getMaxParameterSqlIndex());
                    co.loadThis();
                    co.getField(FIELD_NAME_FIRST_RESULT);
                    co.invokeInterface(TYPE_PreparedStatement, SIG_setInt);
                }
            }

            co.mark(labelParametersSet);

            // reset firstResult, maxResults

            // firstResult = 0;
            co.loadThis();
            co.push(0);
            co.putField(FIELD_NAME_FIRST_RESULT);
            // maxResults = 0;
            co.loadThis();
            co.push(0);
            co.putField(FIELD_NAME_MAX_RESULTS);
        }

        // ps.setFetchSize(fetchSize);
        co.loadLocal(localPreparedStatement);
        co.loadThis();
        generator.emitGetField(co, FIELD_NAME_FETCH_SIZE);
        co.invokeInterface(TYPE_PreparedStatement, SIG_setFetchSize);

        ParameterMappingGenerator pmg = new ParameterMappingGenerator(co, localPreparedStatement,
                null, null, localParameterIndexOffset);
        mapper.acceptParameterMappers(pmg);

        // ps.executeQuery();
        co.loadLocal(localPreparedStatement);
        co.invokeInterface(TYPE_PreparedStatement, SIG_executeQuery);
        co.storeLocal(localResultSet);

        // try {
        tryBlockResultSet = co.beginBlock();

        ResultMapping resultMapping = null;
        for (ResultMapping rm : mapper.getResults()) {
            if (!rm.isMapKey()) {
                resultMapping = rm;
                break;
            }
        }

        Label labelWhile = co.newLabel();
        Label labelFinally = co.newLabel();

        Local localResult = co.makeLocal("result", Type.getType(resultMapping.getBeanType() != null ? resultMapping
                .getBeanType() : resultMapping.getType()));
        // while (rs.next()) {
        co.mark(labelWhile);
        co.loadLocal(localResultSet);
        co.invokeInterface(TYPE_ResultSet, SIG_next);
        co.ifZCmp(MethodGenerator.EQ, labelFinally);

        if (!(mapper.getResults().size() == 1 && resultMapping.usesAtomic())
                && !(usesMap && mapper.getResults().size() == 2 && resultMapping.usesAtomic())) {
            EmitUtils.createAndStoreNewResultObject(co, mapper, localResultSet, localResult);
        }

        // get results
        ResultMappingGenerator rmp = new ResultMappingGenerator(co, localResultSet, localResult, localMapKey, false, null);
        mapper.acceptResultMappers(rmp);

        if (usesMap) {
            co.loadLocal(localResultCollection);
            co.loadLocal(localMapKey);
            co.loadLocal(localResult);
            co.invokeInterface(TYPE_Map, SIG_put);
            co.pop();
        } else {
            // add result
            co.loadLocal(localResultCollection);
            co.loadLocal(localResult);
            co.invokeInterface(TYPE_Collection, SIG_add);
            co.pop();
        }

        // } // end while
        co.goTo(labelWhile);

        // finally block
        co.mark(labelFinally);

        tryBlockResultSet.end();
        EmitUtils.emitClose(co, localResultSet);

        tryBlockStatement.end();
        EmitUtils.emitClose(co, localPreparedStatement);

        tryBlockConnection.end();
        EmitUtils.emitUngetConnection(co, generator, localConnection);

        // return result
        co.loadLocal(localResultCollection);
        co.returnValue();
        // }

        // exception handlers
        EmitUtils.emitCatchException(co, tryBlockResultSet, null);
        Block tryBlockResultSet2 = co.beginBlock();
        Block tryBlockStatement2 = co.beginBlock();
        co.storeLocal(localException);
        EmitUtils.emitClose(co, localResultSet);
        co.loadLocal(localException);
        co.throwException();
        tryBlockResultSet2.end();

        EmitUtils.emitCatchException(co, tryBlockStatement, null);
        EmitUtils.emitCatchException(co, tryBlockResultSet2, null);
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

    private static final int PAGING_NONE = 0;
    private static final int PAGING_LIMIT = 1;
    private static final int PAGING_LIMIT_OFFSET = 2;

    /*
     * Jumps to labelLimit or labelLimitOffset depending on the paging mode, falls through for PAGING_NONE.
     */
    private static void emitJumpOnPagingMode(MethodGenerator co, Local localPagingMode, Label labelLimit, Label labelLimitOffset) {
        co.loadLocal(localPagingMode);
        co.push(PAGING_LIMIT);
        co.ifICmp(MethodGenerator.EQ, labelLimit);
        co.loadLocal(localPagingMode);
        co.push(PAGING_LIMIT_OFFSET);
        co.ifICmp(MethodGenerator.EQ, labelLimitOffset);
    }

    private static void emitPrepareStatement(MethodGenerator co, Mapper mapper, Local localConnection,
                                             Local localPreparedStatement, String sql) {
        co.loadLocal(localConnection);
        pushSql(co, mapper, sql);
        co.invokeInterface(TYPE_Connection, SIG_prepareStatement);
        co.storeLocal(localPreparedStatement);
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
