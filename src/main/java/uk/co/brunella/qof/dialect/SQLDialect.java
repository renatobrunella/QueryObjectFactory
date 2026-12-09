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
package uk.co.brunella.qof.dialect;

import uk.co.brunella.qof.Paging;

/**
 * Defines database specific SQL syntax.
 * <p>
 * Implement this interface to support database specific SQL syntax, which the
 * code generator currently uses to implement paging. Set the dialect with
 * {@code QueryObjectFactory.setSQLDialect(SQLDialect)}.
 *
 * @see Paging
 */
public interface SQLDialect {

    /**
     * Returns a modified SQL select statement that limits the number of rows returned.
     * This is used to implement paging.
     *
     * <p>The returned statement has a {@code ?} parameter for the maximum number of rows.
     * If {@code hasOffset} is {@code true}, it has an additional {@code ?} parameter for
     * the offset.</p>
     *
     * @param sql       the SQL select statement
     * @param hasOffset {@code true} if an offset parameter is required
     * @return the modified SQL statement
     * @see Paging
     * @see #limitParametersBeforeQueryParameters()
     * @see #limitAddOffset()
     * @see #limitOffsetFirst()
     */
    String getLimitString(String sql, boolean hasOffset);

    /**
     * Returns {@code true} if the parameters for the maximum number of rows and the
     * optional offset come before the query parameters in the statement returned by
     * {@link #getLimitString(String, boolean)}. This is used to implement paging.
     *
     * @return {@code true} if the limit parameters come before the query parameters
     */
    boolean limitParametersBeforeQueryParameters();

    /**
     * Returns {@code true} if the limit parameter must be set to the offset plus the
     * maximum number of rows, i.e. to the index of the last row rather than a row count.
     * This is used to implement paging.
     *
     * @return {@code true} if the offset is added to the maximum number of rows
     */
    boolean limitAddOffset();

    /**
     * Returns {@code true} if the offset parameter comes before the parameter for
     * the maximum number of rows. This is used to implement paging.
     *
     * @return {@code true} if the offset parameter comes first
     */
    boolean limitOffsetFirst();
}
