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

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;


/**
 * Interface for custom mapping adapters that are called at runtime.
 *
 * <p>Unlike a {@link GeneratorMappingAdapter}, which emits bytecode, a dynamic mapping adapter
 * is stored in the generated query object and its methods are called when a query runs.</p>
 *
 * @see GeneratorMappingAdapter
 */
public interface DynamicMappingAdapter extends MappingAdapter {

    /**
     * Sets {@code value} as a parameter of a prepared statement.
     *
     * <p>{@code indexes} contains the SQL parameter indexes to pass to methods such as
     * {@code setInt(index, value)}.</p>
     *
     * @param ps      prepared statement
     * @param value   value to set
     * @param indexes array of SQL indexes
     * @throws SQLException if the prepared statement throws
     */
    void set(PreparedStatement ps, Object value, int[] indexes) throws SQLException;

    /**
     * Registers output parameters of a callable statement.
     *
     * @param cs      callable statement
     * @param indexes array of SQL indexes
     * @throws SQLException if the callable statement throws
     */
    void registerOutputParameter(CallableStatement cs, int[] indexes) throws SQLException;

    /**
     * Returns a value read from the current row of a result set.
     *
     * <p>{@code indexes} contains the SQL column indexes to pass to methods such as
     * {@code getInt(index)}.</p>
     *
     * @param rs      result set
     * @param indexes array of SQL indexes
     * @return the mapped value
     * @throws SQLException if the result set throws
     */
    Object get(ResultSet rs, int[] indexes) throws SQLException;

    /**
     * Returns a value read from the current row of a result set by column name.
     *
     * <p>{@code columns} contains the SQL column names to pass to methods such as
     * {@code getInt(name)}.</p>
     *
     * @param rs      result set
     * @param columns array of SQL column names
     * @return the mapped value
     * @throws SQLException if the result set throws
     */
    Object get(ResultSet rs, String[] columns) throws SQLException;

    /**
     * Returns a value read from the output parameters of a callable statement.
     *
     * <p>{@code indexes} contains the SQL parameter indexes to pass to methods such as
     * {@code getInt(index)}.</p>
     *
     * @param cs      callable statement
     * @param indexes array of SQL indexes
     * @return the mapped value
     * @throws SQLException if the callable statement throws
     */
    Object get(CallableStatement cs, int[] indexes) throws SQLException;

}
