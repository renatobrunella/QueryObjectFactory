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
import uk.co.brunella.qof.adapter.DynamicMappingAdapter;
import uk.co.brunella.qof.adapter.GeneratorMappingAdapter;
import uk.co.brunella.qof.mapping.*;
import uk.co.brunella.qof.util.ReflectionUtils;


import static uk.co.brunella.qof.codegen.Constants.*;

/**
 * Internal - generates the code that sets the parameters of a prepared statement from method arguments.
 */
public class ParameterMappingGenerator implements MappingVisitor, NumberMappingVisitor, CharacterMappingVisitor,
        DateTimeMappingVisitor {

    private MethodGenerator co;
    private Local preparedStatement;
    private Local[] currentCollectionObj;
    private int[] collectionIndexes;
    private Local parameterIndexOffset;

    public ParameterMappingGenerator(MethodGenerator co, Local statement, Local[] currentCollectionObjs,
                                     MethodParameterInfo[] parameterInfos, Local parameterIndexOffset) {
        this.co = co;
        this.preparedStatement = statement;
        this.currentCollectionObj = currentCollectionObjs;
        this.parameterIndexOffset = parameterIndexOffset;
        if (parameterInfos != null) {
            collectionIndexes = new int[parameterInfos.length];
            for (int i = 0; i < parameterInfos.length; i++) {
                collectionIndexes[i] = parameterInfos[i].getIndex();
            }
        }
    }

    private void loadValue(int argIndex, java.lang.reflect.Method[] getters, boolean usesCollection, boolean checkForNulls) {
        // is the parameter already on the stack?
        if (argIndex >= 0) {
            // if (currentCollectionObj == null) {
            if (!usesCollection) {
                // load value from a method parameter
                co.loadArg(argIndex);
            } else {
                // load value from the current object of the iterator
                co.loadLocal(currentCollectionObj[findIndex(argIndex)]);
                // co.checkCast(Type.getType(getter.getDeclaringClass()));
            }
        }
        // invoke the getters
        if (getters != null) {
            // does it return a primitive or is there no chaining?
            if (!checkForNulls || getters.length == 1 || getters[getters.length - 1].getReturnType().isPrimitive()) {
                // cannot return null - might throw NullPointerException
                for (java.lang.reflect.Method getter : getters) {
                    Type owner = Type.getType(getter.getDeclaringClass());
                    Method signature = ReflectionUtils.getMethodSignature(getter);
                    if (getter.getDeclaringClass().isInterface()) {
                        co.invokeInterface(owner, signature);
                    } else {
                        co.invokeVirtual(owner, signature);
                    }
                }
            } else {
                Label labelNull = co.newLabel();
                Local temp = null;
                for (int i = 0; i < getters.length; i++) {
                    boolean isLast = i == getters.length - 1;
                    java.lang.reflect.Method getter = getters[i];
                    if (temp != null) {
                        co.loadLocal(temp);
                    }
                    Type owner = Type.getType(getter.getDeclaringClass());
                    Method signature = ReflectionUtils.getMethodSignature(getter);
                    if (getter.getDeclaringClass().isInterface()) {
                        co.invokeInterface(owner, signature);
                    } else {
                        co.invokeVirtual(owner, signature);
                    }
                    temp = co.makeLocal("temp", TYPE_Object);
                    co.storeLocal(temp);
                    if (!isLast) {
                        co.loadLocal(temp);
                        co.ifNull(labelNull);
                    }
                }
                Label labelNotNull = co.newLabel();
                co.goTo(labelNotNull);
                co.mark(labelNull);
                co.aconstNull();
                co.storeLocal(temp);
                co.mark(labelNotNull);
                co.loadLocal(temp);
            }
        }
    }

    private int findIndex(int argIndex) {
        for (int i = 0; i < collectionIndexes.length; i++) {
            if (collectionIndexes[i] == argIndex) {
                return i;
            }
        }
        throw new RuntimeException("Inconsistent state");
    }

    // implementation of MappingVisitor

    public final void visit(Mapper mapper, AbstractNumberMapping mapping) {
        mapping.accept(mapper, (NumberMappingVisitor) this);
    }

    public final void visit(Mapper mapper, AbstractCharacterMapping mapping) {
        mapping.accept(mapper, (CharacterMappingVisitor) this);
    }

    public final void visit(Mapper mapper, AbstractDateTimeMapping mapping) {
        mapping.accept(mapper, (DateTimeMappingVisitor) this);
    }

    // implementation of NumberMappingVisitor

    public void visit(Mapper mapper, AbstractNumberMapping.ByteMapping mapping) {
        generateParameterMapping(mapping, TYPE_Byte, TYPE_byte, SIG_byteValue, SIG_setByte, java.sql.Types.TINYINT);
    }

    public void visit(Mapper mapper, AbstractNumberMapping.ShortMapping mapping) {
        generateParameterMapping(mapping, TYPE_Short, TYPE_short, SIG_shortValue, SIG_setShort, java.sql.Types.SMALLINT);
    }

    public void visit(Mapper mapper, AbstractNumberMapping.IntegerMapping mapping) {
        generateParameterMapping(mapping, TYPE_Integer, TYPE_int, SIG_intValue, SIG_setInt, java.sql.Types.INTEGER);
    }

    public void visit(Mapper mapper, AbstractNumberMapping.LongMapping mapping) {
        generateParameterMapping(mapping, TYPE_Long, TYPE_long, SIG_longValue, SIG_setLong, java.sql.Types.BIGINT);
    }

    public void visit(Mapper mapper, AbstractNumberMapping.FloatMapping mapping) {
        generateParameterMapping(mapping, TYPE_Float, TYPE_float, SIG_floatValue, SIG_setFloat, java.sql.Types.REAL);
    }

    public void visit(Mapper mapper, AbstractNumberMapping.DoubleMapping mapping) {
        generateParameterMapping(mapping, TYPE_Double, TYPE_double, SIG_doubleValue, SIG_setDouble, java.sql.Types.DOUBLE);
    }

    public void visit(Mapper mapper, AbstractNumberMapping.BooleanMapping mapping) {
        generateParameterMapping(mapping, TYPE_Boolean, TYPE_boolean, SIG_booleanValue, SIG_setBoolean, java.sql.Types.BOOLEAN);
    }

    private void generateParameterMapping(ParameterMapping mapping, Type boxedType, Type unboxedType,
                                          Method signatureUnbox, Method signatureSet, int sqlType) {
        int argIndex = mapping.getIndex();
        int sqlIndex = mapping.getSqlIndexes()[0];
        java.lang.reflect.Method[] getters = mapping.getGetters();
        Class<?> objectType = mapping.getType();

        if (mapping.usesArray()) {
            Local localIndex = co.makeLocal("index", TYPE_int);
            co.push(0);
            co.storeLocal(localIndex);
            Label labelLoopTest = co.newLabel();
            co.goTo(labelLoopTest);
            Label labelLoopStart = co.newLabel();
            co.mark(labelLoopStart);

            co.loadLocal(preparedStatement);
            co.push(sqlIndex);
            co.loadLocal(parameterIndexOffset);
            co.math(MethodGenerator.ADD, TYPE_int);
            co.loadArg(argIndex);
            co.loadLocal(localIndex);
            if (objectType.isPrimitive()) {
                if (getters != null) {
                    co.arrayLoad(Type.getType(getters[0].getDeclaringClass()));
                    loadValue(-1, getters, mapping.usesCollection(), false);
                } else {
                    co.arrayLoad(unboxedType);
                }
            } else {
                // should we check null values?
                if (getters != null) {
                    co.arrayLoad(Type.getType(getters[0].getDeclaringClass()));
                    loadValue(-1, getters, mapping.usesCollection(), false);
                } else {
                    co.arrayLoad(boxedType);
                }
                co.invokeVirtual(boxedType, signatureUnbox);
            }

            co.invokeInterface(preparedStatement.getType(), signatureSet);

            co.iinc(parameterIndexOffset, 1);

            co.iinc(localIndex, 1);
            co.mark(labelLoopTest);
            co.loadLocal(localIndex);
            co.loadArg(argIndex);
            co.arrayLength();
            co.ifICmp(MethodGenerator.LT, labelLoopStart);

            co.iinc(parameterIndexOffset, -1);

        } else {

            if (!objectType.isPrimitive()) {
                // it's an Integer
                Label lIsNull = co.newLabel();
                Label lEnd = co.newLabel();
                // if (value != null) ps.setInt(index, value.intValue);
                loadValue(argIndex, getters, mapping.usesCollection(), true);
                co.ifNull(lIsNull);
                co.loadLocal(preparedStatement);
                co.push(sqlIndex);
                if (parameterIndexOffset != null) {
                    co.loadLocal(parameterIndexOffset);
                    co.math(MethodGenerator.ADD, TYPE_int);
                }
                loadValue(argIndex, getters, mapping.usesCollection(), false);
                co.invokeVirtual(boxedType, signatureUnbox);
                co.invokeInterface(preparedStatement.getType(), signatureSet);
                co.goTo(lEnd);
                // else ps.setNull(index, java.sql.Type.NUMERIC);
                co.mark(lIsNull);
                co.loadLocal(preparedStatement);
                co.push(sqlIndex);
                // co.push(java.sql.Types.NUMERIC);
                co.push(sqlType);
                co.invokeInterface(preparedStatement.getType(), SIG_setNull);

                co.mark(lEnd);

            } else {
                // it's an int
                // setInt(index, value);
                co.loadLocal(preparedStatement);
                co.push(sqlIndex);
                if (parameterIndexOffset != null) {
                    co.loadLocal(parameterIndexOffset);
                    co.math(MethodGenerator.ADD, TYPE_int);
                }
                loadValue(argIndex, getters, mapping.usesCollection(), false);
                co.invokeInterface(preparedStatement.getType(), signatureSet);
            }
        }
    }

    // implementation of CharacterMappingVisitor

    public final void visit(Mapper mapper, AbstractCharacterMapping.StringMapping mapping) {
        int argIndex = mapping.getIndex();
        int sqlIndex = mapping.getSqlIndexes()[0];
        java.lang.reflect.Method[] getters = mapping.getGetters();

        if (mapping.usesArray()) {
            Local localIndex = co.makeLocal("index", TYPE_int);
            co.push(0);
            co.storeLocal(localIndex);
            Label labelLoopTest = co.newLabel();
            co.goTo(labelLoopTest);
            Label labelLoopStart = co.newLabel();
            co.mark(labelLoopStart);

            co.loadLocal(preparedStatement);
            co.push(sqlIndex);
            co.loadLocal(parameterIndexOffset);
            co.math(MethodGenerator.ADD, TYPE_int);
            co.loadArg(argIndex);
            co.loadLocal(localIndex);
            co.arrayLoad(TYPE_String);

            co.invokeInterface(preparedStatement.getType(), SIG_setString);

            co.iinc(parameterIndexOffset, 1);

            co.iinc(localIndex, 1);
            co.mark(labelLoopTest);
            co.loadLocal(localIndex);
            co.loadArg(argIndex);
            co.arrayLength();
            co.ifICmp(MethodGenerator.LT, labelLoopStart);

            co.iinc(parameterIndexOffset, -1);

        } else {
            // setString(index, value);
            co.loadLocal(preparedStatement);
            co.push(sqlIndex);
            if (parameterIndexOffset != null) {
                co.loadLocal(parameterIndexOffset);
                co.math(MethodGenerator.ADD, TYPE_int);
            }
            loadValue(argIndex, getters, mapping.usesCollection(), true);
            co.invokeInterface(preparedStatement.getType(), SIG_setString);
        }
    }

    public final void visit(Mapper mapper, AbstractCharacterMapping.CharacterMapping mapping) {
        int argIndex = mapping.getIndex();
        int sqlIndex = mapping.getSqlIndexes()[0];
        java.lang.reflect.Method[] getters = mapping.getGetters();
        Class<?> objectType = mapping.getType();

        if (mapping.usesArray()) {
            Local localIndex = co.makeLocal("index", TYPE_int);
            co.push(0);
            co.storeLocal(localIndex);
            Label labelLoopTest = co.newLabel();
            co.goTo(labelLoopTest);
            Label labelLoopStart = co.newLabel();
            co.mark(labelLoopStart);

            co.loadLocal(preparedStatement);
            co.push(sqlIndex);
            co.loadLocal(parameterIndexOffset);
            co.math(MethodGenerator.ADD, TYPE_int);
            co.loadArg(argIndex);
            co.loadLocal(localIndex);

            if (objectType.isPrimitive()) {
                // it's a char
                // Character.toString(char)
                co.arrayLoad(TYPE_char);
                co.invokeStatic(TYPE_Character, new Method("toString", "(C)Ljava/lang/String;"));
            } else {
                // it's a Character
                co.arrayLoad(TYPE_Character);
                co.dup();
                Label labelEnd = co.newLabel();
                Label labelNull = co.newLabel();
                co.ifNull(labelNull);
                co.invokeVirtual(TYPE_Character, new Method("toString", "()Ljava/lang/String;"));
                co.goTo(labelEnd);
                co.mark(labelNull);
                co.pop();
                co.aconstNull();
                co.mark(labelEnd);
            }
            co.invokeInterface(preparedStatement.getType(), SIG_setString);

            co.iinc(parameterIndexOffset, 1);

            co.iinc(localIndex, 1);
            co.mark(labelLoopTest);
            co.loadLocal(localIndex);
            co.loadArg(argIndex);
            co.arrayLength();
            co.ifICmp(MethodGenerator.LT, labelLoopStart);

            co.iinc(parameterIndexOffset, -1);

        } else {
            // setString(index, value);
            co.loadLocal(preparedStatement);
            co.push(sqlIndex);
            if (parameterIndexOffset != null) {
                co.loadLocal(parameterIndexOffset);
                co.math(MethodGenerator.ADD, TYPE_int);
            }
            if (objectType.isPrimitive()) {
                // it's a char
                // Character.toString(char)
                loadValue(argIndex, getters, mapping.usesCollection(), false);
                co.invokeStatic(TYPE_Character, new Method("toString", "(C)Ljava/lang/String;"));
            } else {
                // it's a Character
                loadValue(argIndex, getters, mapping.usesCollection(), true);
                co.dup();
                Label labelEnd = co.newLabel();
                Label labelNull = co.newLabel();
                co.ifNull(labelNull);
                co.invokeVirtual(TYPE_Character, new Method("toString", "()Ljava/lang/String;"));
                co.goTo(labelEnd);
                co.mark(labelNull);
                co.pop();
                co.aconstNull();
                co.mark(labelEnd);
            }
            co.invokeInterface(preparedStatement.getType(), SIG_setString);
        }
    }

    // implementation of DateTimeVisitor

    public void visit(Mapper mapper, AbstractDateTimeMapping.DateMapping mapping) {
        generateParameterMapping(mapping, TYPE_sqlDate, SIG_setDate, java.sql.Types.DATE);
    }

    public void visit(Mapper mapper, AbstractDateTimeMapping.TimeMapping mapping) {
        generateParameterMapping(mapping, TYPE_sqlTime, SIG_setTime, java.sql.Types.TIME);
    }

    public void visit(Mapper mapper, AbstractDateTimeMapping.TimestampMapping mapping) {
        generateParameterMapping(mapping, TYPE_sqlTimestamp, SIG_setTimestamp, java.sql.Types.TIMESTAMP);
    }

    public final void generateParameterMapping(AbstractDateTimeMapping mapping, Type sqlType, Method sqlTypeSet,
                                               int sqlTypeCode) {
        int argIndex = mapping.getIndex();
        int sqlIndex = mapping.getSqlIndexes()[0];
        java.lang.reflect.Method[] getters = mapping.getGetters();

        if (mapping.usesArray()) {
            Local localIndex = co.makeLocal("index", TYPE_int);
            co.push(0);
            co.storeLocal(localIndex);
            Label labelLoopTest = co.newLabel();
            co.goTo(labelLoopTest);
            Label labelLoopStart = co.newLabel();
            co.mark(labelLoopStart);

            co.loadLocal(preparedStatement);
            co.push(sqlIndex);
            co.loadLocal(parameterIndexOffset);
            co.math(MethodGenerator.ADD, TYPE_int);

            co.newInstance(sqlType);
            co.dup();

            co.loadArg(argIndex);
            co.loadLocal(localIndex);
            co.arrayLoad(uk.co.brunella.qof.codegen.Constants.TYPE_Object);

            co.invokeVirtual(TYPE_Date, SIG_getTimeLong);
            co.invokeConstructor(sqlType, new Method("<init>", "(J)V"));
            co.invokeInterface(preparedStatement.getType(), sqlTypeSet);

            co.iinc(parameterIndexOffset, 1);

            co.iinc(localIndex, 1);
            co.mark(labelLoopTest);
            co.loadLocal(localIndex);
            co.loadArg(argIndex);
            co.arrayLength();
            co.ifICmp(MethodGenerator.LT, labelLoopStart);

            co.iinc(parameterIndexOffset, -1);

        } else {

            Label lIsNull = co.newLabel();
            Label lEnd = co.newLabel();
            // if (value != null) setDate(index, new java.sql.Date(value.getTime()));
            loadValue(argIndex, getters, mapping.usesCollection(), true);
            co.ifNull(lIsNull);
            co.loadLocal(preparedStatement);
            co.push(sqlIndex);
            if (parameterIndexOffset != null) {
                co.loadLocal(parameterIndexOffset);
                co.math(MethodGenerator.ADD, TYPE_int);
            }
            co.newInstance(sqlType);
            co.dup();
            loadValue(argIndex, getters, mapping.usesCollection(), false);
            co.invokeVirtual(TYPE_Date, SIG_getTimeLong);
            co.invokeConstructor(sqlType, new Method("<init>", "(J)V"));
            co.invokeInterface(preparedStatement.getType(), sqlTypeSet);
            co.goTo(lEnd);
            // else ps.setNull(index, java.sql.Type.DATE);
            co.mark(lIsNull);
            co.loadLocal(preparedStatement);
            co.push(sqlIndex);
            if (parameterIndexOffset != null) {
                co.loadLocal(parameterIndexOffset);
                co.math(MethodGenerator.ADD, TYPE_int);
            }
            co.push(sqlTypeCode);
            co.invokeInterface(preparedStatement.getType(), SIG_setNull);

            co.mark(lEnd);
        }
    }

    public final void visit(Mapper mapper, AdapterMapping mapping) {
        int argIndex = mapping.getIndex();
        int[] sqlIndexes = mapping.getSqlIndexes();
        java.lang.reflect.Method[] getters = mapping.getGetters();

        if (mapping.usesArray()) {
            if (mapping.getAdapter().getNumberOfColumns() != 1) {
                throw new RuntimeException("Only adapters for one column can be used for in-clauses");
            }

            Local localIndex = co.makeLocal("index", TYPE_int);
            co.push(0);
            co.storeLocal(localIndex);
            Label labelLoopTest = co.newLabel();
            co.goTo(labelLoopTest);
            Label labelLoopStart = co.newLabel();
            co.mark(labelLoopStart);

            if (mapping.getAdapter() instanceof GeneratorMappingAdapter) {
                // load the argument on top of the stack
                co.loadArg(argIndex);
                co.loadLocal(localIndex);
                co.arrayLoad(uk.co.brunella.qof.codegen.Constants.TYPE_Object);
                ((GeneratorMappingAdapter) mapping.getAdapter()).generateToPreparedStatement(
                        mapping, co, preparedStatement, sqlIndexes, parameterIndexOffset);
            } else if (mapping.getAdapter() instanceof DynamicMappingAdapter) {
                co.getField(QueryObjectGenerator.getAdapterFieldName(mapping.getAdapter().getClass()));
                // set(PreparedStatement ps, Object value, int[] indexes)
                co.loadLocal(preparedStatement);
                co.loadArg(argIndex);
                co.loadLocal(localIndex);
                co.arrayLoad(uk.co.brunella.qof.codegen.Constants.TYPE_Object);
                // new int[] {...}
                co.push(sqlIndexes.length);
                co.newArray(TYPE_int);
                for (int i = 0; i < sqlIndexes.length; i++) {
                    co.dup();
                    co.push(i);
                    co.push(sqlIndexes[i]);
                    if (parameterIndexOffset != null) {
                        co.loadLocal(parameterIndexOffset);
                        co.math(MethodGenerator.ADD, TYPE_int);
                    }
                    co.arrayStore(TYPE_int);
                }
                co.invokeInterface(Type.getType(DynamicMappingAdapter.class),
                        new Method("set", "(Ljava/sql/PreparedStatement;Ljava/lang/Object;[I)V"));
            } else {
                throw new RuntimeException("Unsupported adapter type " + mapping.getAdapter());
            }

            co.iinc(parameterIndexOffset, 1);

            co.iinc(localIndex, 1);
            co.mark(labelLoopTest);
            co.loadLocal(localIndex);
            co.loadArg(argIndex);
            co.arrayLength();
            co.ifICmp(MethodGenerator.LT, labelLoopStart);

            co.iinc(parameterIndexOffset, -1);

        } else {
            if (mapping.getAdapter() instanceof GeneratorMappingAdapter) {
                loadValue(argIndex, getters, mapping.usesCollection(), true);
                ((GeneratorMappingAdapter) mapping.getAdapter()).generateToPreparedStatement(
                        mapping, co, preparedStatement, sqlIndexes, parameterIndexOffset);

            } else if (mapping.getAdapter() instanceof DynamicMappingAdapter) {
                co.getField(QueryObjectGenerator.getAdapterFieldName(mapping.getAdapter().getClass()));
                // set(PreparedStatement ps, Object value, int[] indexes)
                co.loadLocal(preparedStatement);
                loadValue(argIndex, getters, mapping.usesCollection(), true);
                // new int[] {...}
                co.push(sqlIndexes.length);
                co.newArray(TYPE_int);
                for (int i = 0; i < sqlIndexes.length; i++) {
                    co.dup();
                    co.push(i);
                    co.push(sqlIndexes[i]);
                    if (parameterIndexOffset != null) {
                        co.loadLocal(parameterIndexOffset);
                        co.math(MethodGenerator.ADD, TYPE_int);
                    }
                    co.arrayStore(TYPE_int);
                }
                co.invokeInterface(Type.getType(DynamicMappingAdapter.class),
                        new Method("set", "(Ljava/sql/PreparedStatement;Ljava/lang/Object;[I)V"));
            } else {
                throw new RuntimeException("Unsupported adapter type " + mapping.getAdapter());
            }
        }
    }

}
