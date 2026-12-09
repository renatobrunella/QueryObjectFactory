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
import uk.co.brunella.qof.mapping.ParameterMapping;
import uk.co.brunella.qof.mapping.ResultMapping;

/**
 * Interface for custom mapping adapters that generate bytecode.
 *
 * <p>The methods of this interface are called while a query object class is generated. Each method
 * emits instructions through the given {@link MethodGenerator}; the emitted code is inlined into
 * the generated query method.</p>
 *
 * @see DynamicMappingAdapter
 */
public interface GeneratorMappingAdapter extends MappingAdapter {
    /**
     * Generates code that reads a value from the current row of a result set or from a callable
     * statement and leaves it on top of the operand stack.
     *
     * <p>{@code indexes} contains the SQL column or parameter indexes to pass to methods such as
     * {@code getInt(index)}.</p>
     *
     * @param resultMapping the result mapping
     * @param co            the method generator to emit code to
     * @param result        local variable holding the {@code ResultSet} or {@code CallableStatement}
     * @param indexes       array of SQL indexes
     */
    void generateFromResult(ResultMapping resultMapping, MethodGenerator co, Local result, int[] indexes);

    /**
     * Generates code that reads a value from the current row of a result set by column name and
     * leaves it on top of the operand stack.
     *
     * <p>{@code columns} contains the SQL column names to pass to methods such as
     * {@code getInt(name)}.</p>
     *
     * @param resultMapping the result mapping
     * @param co            the method generator to emit code to
     * @param resultSet     local variable holding the {@code ResultSet}
     * @param columns       array of SQL column names
     */
    void generateFromResultSet(ResultMapping resultMapping, MethodGenerator co, Local resultSet, String[] columns);

    /**
     * Generates code that pops the value on top of the operand stack and sets it as a parameter of
     * a prepared statement.
     *
     * <p>{@code indexes} contains the SQL parameter indexes to pass to methods such as
     * {@code setInt(index, value)}. If {@code indexOffset} is not {@code null}, the generated code
     * must add its value to each index.</p>
     *
     * @param parameterMapping  the parameter mapping
     * @param co                the method generator to emit code to
     * @param preparedStatement local variable holding the {@code PreparedStatement}
     * @param indexes           array of SQL indexes
     * @param indexOffset       local {@code int} variable holding an offset to add to the indexes, or {@code null}
     */
    void generateToPreparedStatement(ParameterMapping parameterMapping, MethodGenerator co, Local preparedStatement, int[] indexes, Local indexOffset);

    /**
     * Generates code that registers output parameters of a callable statement.
     *
     * @param resultMapping     the result mapping
     * @param co                the method generator to emit code to
     * @param callableStatement local variable holding the {@code CallableStatement}
     * @param indexes           array of SQL indexes
     */
    void generateRegisterOutputParameters(ResultMapping resultMapping, MethodGenerator co, Local callableStatement, int[] indexes);
}
