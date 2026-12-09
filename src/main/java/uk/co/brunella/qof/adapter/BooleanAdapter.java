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
 * Generator mapping adapter that maps {@code VARCHAR} columns to {@code boolean} and
 * {@code Boolean} values and vice versa.
 *
 * <p>Examples:</p>
 * <pre>
 *   (1) BooleanAdapter.register("yesno", "Y", "N", false, true);
 *
 *   (2) BooleanAdapter.register("true-false", "true", "false", true, false);
 *
 *   (3) BooleanAdapter.register("bigX", "X", null, true, true);
 * </pre>
 *
 * <p>(1) Maps {@code true} to "Y" and {@code false} to "N". The mapping is not case-sensitive
 * ("y" is read as {@code true} as well) and allows null values (an SQL {@code NULL} is read as
 * {@code false} if the type is {@code boolean}).</p>
 *
 * <p>(2) Maps {@code true} to "true" and {@code false} to "false". The mapping is case-sensitive
 * and does not allow null values.</p>
 *
 * <p>(3) Maps {@code true} to "X" and {@code false} to SQL {@code NULL}. The mapping is
 * case-sensitive and allows null values. Any value other than "X" is read as {@code false}.</p>
 *
 * <p>If a false string is defined, reading a value that matches neither the true nor the false
 * string throws an {@code SQLException}.</p>
 *
 * @see #registerYesNo()
 * @see #register(String, String, String, boolean, boolean)
 */
public class BooleanAdapter implements GeneratorMappingAdapter {

    private final static Method SIG_toUpperCase = new Method("toUpperCase", "()Ljava/lang/String;");
    private final static Method SIG_equals = new Method("equals", "(Ljava/lang/Object;)Z");
    private static Set<Class<?>> typeSet;

    static {
        typeSet = new HashSet<>();
        typeSet.add(boolean.class);
        typeSet.add(Boolean.class);
    }

    private String typeName;
    private String trueString;
    private String falseString;
    private boolean caseSensitive;
    private boolean allowNull;

    private BooleanAdapter(String typeName, String trueString, String falseString, boolean caseSensitive, boolean allowNull) {
        if (trueString == null) {
            throw new IllegalArgumentException("trueString must not be null");
        }
        this.typeName = typeName;
        this.trueString = trueString;
        this.falseString = falseString;
        this.caseSensitive = caseSensitive;
        this.allowNull = allowNull;
    }

    /**
     * Registers a yes/no adapter globally with the name "yesno".
     *
     * <p>The adapter maps "Y" to {@code true} and "N" to {@code false}, is not case-sensitive and
     * allows null values.</p>
     */
    public static void registerYesNo() {
        QueryObjectFactoryDelegator.registerMapper_(null, "yesno", new BooleanAdapter("yesno", "Y", "N", false, true));
    }

    /**
     * Registers a {@code BooleanAdapter} with the given name for the class loader of the calling class.
     *
     * @param typeName      the type name to use in parameter and result definitions
     * @param trueString    the string representing {@code true}; must not be {@code null}
     * @param falseString   the string representing {@code false}, or {@code null} to map {@code false}
     *                      to SQL {@code NULL}
     * @param caseSensitive {@code true} if the mapping is case-sensitive
     * @param allowNull     {@code true} if null values are allowed
     * @throws IllegalArgumentException if {@code trueString} is {@code null}
     */
    public static void register(String typeName, String trueString, String falseString, boolean caseSensitive, boolean allowNull) {
        Class<?> caller = CallStackIntrospector.getCaller();
        QueryObjectFactoryDelegator.registerMapper_(caller, typeName, new BooleanAdapter(typeName, trueString, falseString, caseSensitive, allowNull));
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
        Label labelNull = co.newLabel();
        Label labelNotFalse = co.newLabel();
        Label labelEnd = co.newLabel();
        Local localString = co.makeLocal("string", Constants.TYPE_String);
        Local localTrueFalse = co.makeLocal("trueFalse", Constants.TYPE_boolean);
        Local localResult = null;
        if (resultMapping.getType() == Boolean.class) {
            localResult = co.makeLocal("result", Constants.TYPE_Boolean);
        }
        co.storeLocal(localString);
        co.loadLocal(localString);
        co.ifNull(labelNull);
        // not null
        co.loadLocal(localString);
        if (!caseSensitive) {
            co.invokeVirtual(Constants.TYPE_String, SIG_toUpperCase);
            co.push(trueString.toUpperCase());
        } else {
            co.push(trueString);
        }
        co.invokeVirtual(Type.getType(Object.class), SIG_equals);
        co.storeLocal(localTrueFalse);
        if (falseString != null) {
            co.loadLocal(localTrueFalse);
            co.ifZCmp(MethodGenerator.NE, labelNotFalse);
            co.loadLocal(localString);
            if (!caseSensitive) {
                co.invokeVirtual(Constants.TYPE_String, SIG_toUpperCase);
                co.push(falseString.toUpperCase());
            } else {
                co.push(falseString);
            }
            co.invokeVirtual(Type.getType(Object.class), SIG_equals);
            // negate result
            Label labelIsFalse = co.newLabel();
            Label labelIsTrueFalseEnd = co.newLabel();

            co.ifZCmp(MethodGenerator.EQ, labelIsFalse);
            co.push(false);
            co.goTo(labelIsTrueFalseEnd);
            co.mark(labelIsFalse);
            co.push(true);
            co.mark(labelIsTrueFalseEnd);

            co.storeLocal(localTrueFalse);
            co.loadLocal(localTrueFalse);
            co.ifZCmp(MethodGenerator.EQ, labelNotFalse);
            co.throwException(Constants.TYPE_SQLException, "invalid value for mapper \"" + typeName + "\"");
            co.mark(labelNotFalse);
        }
        if (resultMapping.getType() == Boolean.class) {
            co.loadLocal(localTrueFalse);
            co.invokeStatic(Constants.TYPE_Boolean, Constants.SIG_Boolean_valueOf);
            co.storeLocal(localResult);
        }

        co.goTo(labelEnd);

        co.mark(labelNull);
        // null
        if (falseString != null) {
            if (allowNull) {
                if (resultMapping.getType() == Boolean.class) {
                    co.aconstNull();
                    co.storeLocal(localResult);
                } else {
                    co.push(false);
                    co.storeLocal(localTrueFalse);
                }
            } else {
                co.throwException(Constants.TYPE_SQLException, "null value not allowed for mapper \"" + typeName + "\"");
            }
        } else {
            if (resultMapping.getType() == Boolean.class) {
                co.push(false);
                co.invokeStatic(Constants.TYPE_Boolean, Constants.SIG_Boolean_valueOf);
                co.storeLocal(localResult);
            } else {
                co.push(false);
                co.storeLocal(localTrueFalse);
            }
        }
        co.mark(labelEnd);
        if (resultMapping.getType() == Boolean.class) {
            co.loadLocal(localResult);
        } else {
            co.loadLocal(localTrueFalse);
        }
    }

    public void generateToPreparedStatement(ParameterMapping parameterMapping, MethodGenerator co, Local preparedStatement, int[] indexes, Local indexOffset) {
        Label labelFalse = co.newLabel();
        Label labelTrueFalseEnd = co.newLabel();
        if (parameterMapping.getType() == Boolean.class) {
            // Boolean type
            Local localBoolean = co.makeLocal("booleanValue", Constants.TYPE_Boolean);
            co.storeLocal(localBoolean);
            co.loadLocal(localBoolean);
            Label labelNull = co.newLabel();
            Label labelEnd = co.newLabel();
            co.ifNull(labelNull);
            // not null
            if (falseString != null) {
                co.loadLocal(preparedStatement);
                co.push(indexes[0]);
                if (indexOffset != null) {
                    co.loadLocal(indexOffset);
                    co.math(MethodGenerator.ADD, Constants.TYPE_int);
                }
                co.loadLocal(localBoolean);
                co.invokeVirtual(Constants.TYPE_Boolean, Constants.SIG_booleanValue);
                co.ifZCmp(MethodGenerator.EQ, labelFalse);
                // true
                co.push(trueString);
                co.goTo(labelTrueFalseEnd);
                //false
                co.mark(labelFalse);
                co.push(falseString);
                co.mark(labelTrueFalseEnd);
                co.invokeInterface(Constants.TYPE_PreparedStatement, Constants.SIG_setString);
                co.goTo(labelEnd);
            } else {
                co.loadLocal(localBoolean);
                co.invokeVirtual(Constants.TYPE_Boolean, Constants.SIG_booleanValue);
                co.ifZCmp(MethodGenerator.EQ, labelFalse);
                // true
                co.loadLocal(preparedStatement);
                co.push(indexes[0]);
                if (indexOffset != null) {
                    co.loadLocal(indexOffset);
                    co.math(MethodGenerator.ADD, Constants.TYPE_int);
                }
                co.push(trueString);
                co.invokeInterface(Constants.TYPE_PreparedStatement, Constants.SIG_setString);
                co.goTo(labelTrueFalseEnd);
                //false
                co.mark(labelFalse);
                co.loadLocal(preparedStatement);
                co.push(indexes[0]);
                if (indexOffset != null) {
                    co.loadLocal(indexOffset);
                    co.math(MethodGenerator.ADD, Constants.TYPE_int);
                }
                co.push(java.sql.Types.VARCHAR);
                co.invokeInterface(Constants.TYPE_PreparedStatement, Constants.SIG_setNull);

                co.mark(labelTrueFalseEnd);
                co.goTo(labelEnd);
            }

            co.mark(labelNull);
            // null
            if (allowNull) {
                co.loadLocal(preparedStatement);
                co.push(indexes[0]);
                if (indexOffset != null) {
                    co.loadLocal(indexOffset);
                    co.math(MethodGenerator.ADD, Constants.TYPE_int);
                }
                co.push(java.sql.Types.VARCHAR);
                co.invokeInterface(Constants.TYPE_PreparedStatement, Constants.SIG_setNull);
            } else {
                co.throwException(Constants.TYPE_SQLException, "null value not allowed for mapper \"" + typeName + "\"");
            }
            co.mark(labelEnd);
        } else {
            // boolean type
            Local localBoolean = co.makeLocal("booleanValue", Constants.TYPE_boolean);
            co.storeLocal(localBoolean);
            if (falseString != null) {
                co.loadLocal(preparedStatement);
                co.push(indexes[0]);
                if (indexOffset != null) {
                    co.loadLocal(indexOffset);
                    co.math(MethodGenerator.ADD, Constants.TYPE_int);
                }
                co.loadLocal(localBoolean);
                co.ifZCmp(MethodGenerator.EQ, labelFalse);
                // true
                co.push(trueString);
                co.goTo(labelTrueFalseEnd);
                //false
                co.mark(labelFalse);
                co.push(falseString);

                co.mark(labelTrueFalseEnd);
                co.invokeInterface(Constants.TYPE_PreparedStatement, Constants.SIG_setString);
            } else {
                co.loadLocal(localBoolean);
                co.ifZCmp(MethodGenerator.EQ, labelFalse);
                // true
                co.loadLocal(preparedStatement);
                co.push(indexes[0]);
                if (indexOffset != null) {
                    co.loadLocal(indexOffset);
                    co.math(MethodGenerator.ADD, Constants.TYPE_int);
                }
                co.push(trueString);
                co.invokeInterface(Constants.TYPE_PreparedStatement, Constants.SIG_setString);
                co.goTo(labelTrueFalseEnd);
                //false
                co.mark(labelFalse);
                co.loadLocal(preparedStatement);
                co.push(indexes[0]);
                if (indexOffset != null) {
                    co.loadLocal(indexOffset);
                    co.math(MethodGenerator.ADD, Constants.TYPE_int);
                }
                co.push(java.sql.Types.VARCHAR);
                co.invokeInterface(Constants.TYPE_PreparedStatement, Constants.SIG_setNull);
                co.mark(labelTrueFalseEnd);
            }
        }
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
        public static void registerMapper_(Class<?> caller, String type, MappingAdapter adapter) {
            unregisterMapper(caller, type);
            registerMapper(caller, type, adapter);
        }
    }

}
