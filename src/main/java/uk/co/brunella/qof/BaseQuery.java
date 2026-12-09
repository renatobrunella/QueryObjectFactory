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
package uk.co.brunella.qof;

import uk.co.brunella.qof.codegen.QueryObjectGenerator;

import java.sql.Connection;

/**
 * Defines methods to get and set the connection, the batch size and the fetch size of a
 * query object. All generated query objects implement {@code BaseQuery}.
 */
public interface BaseQuery {

    /**
     * Returns the connection used by the query object.
     *
     * <p> Generated query methods call this method to obtain the connection before executing
     * a statement and call {@link #ungetConnection(Connection)} afterwards. How the connection
     * is obtained depends on the {@code ConnectionFactoryCustomizer}; by default the connection
     * set with {@link #setConnection(Connection)} is returned.
     *
     * @return the connection
     * @see #setConnection(Connection)
     * @see #ungetConnection(Connection)
     */
    Connection getConnection();

    /**
     * Sets the connection used by the query object.
     *
     * @param connection the connection
     * @see #getConnection
     */
    void setConnection(Connection connection);

    /**
     * Releases a connection obtained with {@link #getConnection()}.
     *
     * <p> Generated query methods call this method after executing a statement. The default
     * implementation does nothing.
     *
     * @param connection the connection
     * @see #getConnection()
     */
    void ungetConnection(Connection connection);

    /**
     * Returns the fetch size.
     *
     * @return fetch size
     * @see #setFetchSize(int)
     */
    int getFetchSize();

    /**
     * Sets the fetch size used by select queries.
     *
     * <p> The initial fetch size is the value of the static field {@code DEFAULT_FETCH_SIZE} if the
     * query definition class or interface defines it, otherwise
     * {@code QueryObjectGenerator.DEFAULT_FETCH_SIZE}:
     *
     * <blockquote><pre>
     *    public static final int DEFAULT_FETCH_SIZE = 100;
     * </pre></blockquote>
     *
     * @param size fetch size
     * @see QueryObjectGenerator#DEFAULT_FETCH_SIZE
     * @see #getFetchSize()
     */
    void setFetchSize(int size);

    /**
     * Returns the batch size.
     *
     * @return batch size
     * @see #setBatchSize(int)
     */
    int getBatchSize();

    /**
     * Sets the batch size used by insert, update, delete and call methods that take collection parameters.
     *
     * <p> A batch size of 0 or less disables batch processing.
     *
     * <p> The initial batch size is the value of the static field {@code DEFAULT_BATCH_SIZE} if the
     * query definition class or interface defines it, otherwise
     * {@code QueryObjectGenerator.DEFAULT_BATCH_SIZE}:
     *
     * <blockquote><pre>
     *    public static final int DEFAULT_BATCH_SIZE = 100;
     * </pre></blockquote>
     *
     * @param size batch size
     * @see QueryObjectGenerator#DEFAULT_BATCH_SIZE
     * @see #getBatchSize()
     */
    void setBatchSize(int size);
}
