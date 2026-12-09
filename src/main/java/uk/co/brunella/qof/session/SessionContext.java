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
package uk.co.brunella.qof.session;

import java.sql.Connection;

/**
 * Manages sessions: starting and stopping them, and providing access to the
 * current session's database connection and user transaction.
 *
 * <p>Session contexts are created by the {@code SessionContextFactory}.</p>
 * <p>A session context holds a separate session for each thread, so a session
 * cannot be shared between threads.</p>
 *
 * <p>A {@code SessionContext} can be used as follows:</p>
 *
 * <blockquote><pre>
 * // get the default session context
 * SessionContext ctx = SessionContextFactory.getContext();
 *
 * // start a new session
 * ctx.startSession();
 *
 * // start a new transaction
 * ctx.getUserTransaction().begin();
 *
 * // get the database connection for the current session
 * Connection con = ctx.getConnection();
 *
 * // do something with the connection
 * ...
 *
 * // commit and end the current transaction
 * ctx.getUserTransaction().commit();
 *
 * // stop the session
 * ctx.stopSession();
 * </pre></blockquote>
 *
 * @see SessionContextFactory
 * @see UserTransaction
 * @since 1.0.0
 */
public interface SessionContext {

    /**
     * Name of the default session context.
     *
     * @since 1.0.0
     */
    String DEFAULT_CONTEXT_NAME = "DEFAULT_CONTEXT";

    /**
     * Starts a new session for the calling thread.
     * <p>
     * Obtains a database connection from the data source and creates a user
     * transaction for the session. The transaction is not begun; call
     * {@code getUserTransaction().begin()} to begin it.
     * <p>
     * The calling thread must call this method before any other method of
     * this session context.
     *
     * @throws SystemException       if an unexpected error occurs, for example if
     *                               no connection can be obtained
     * @throws IllegalStateException if a session is already running in the calling thread
     * @since 1.0.0
     */
    void startSession() throws SystemException;

    /**
     * Stops the session of the calling thread.
     * <p>
     * Closes the session's database connection. If the session was joined
     * (see {@link SessionPolicy}), the session stays open until every
     * participant that started or joined it has called this method.
     *
     * @throws SystemException       if an unexpected error occurs, for example if
     *                               the connection cannot be closed
     * @throws IllegalStateException if no session is running in the calling thread
     * @since 1.0.0
     */
    void stopSession() throws SystemException;

    /**
     * Returns the user transaction of the session belonging to the calling
     * thread.
     *
     * @return the current user transaction
     * @throws IllegalStateException if no session is running in the calling thread
     * @since 1.0.0
     */
    UserTransaction getUserTransaction();

    /**
     * Returns the database connection of the session belonging to the calling
     * thread.
     *
     * @return the current connection
     * @throws IllegalStateException if no session is running in the calling thread
     * @since 1.0.0
     */
    Connection getConnection();
}
