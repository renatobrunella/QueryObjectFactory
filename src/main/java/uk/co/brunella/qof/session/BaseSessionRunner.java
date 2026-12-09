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
import java.sql.SQLException;

/**
 * Abstract base class for implementing a {@code SessionRunner}.
 *
 * <p>The {@code execute} methods start or join a session (depending on the
 * session policy), begin a transaction and call {@code run}. Then:</p>
 * <ul>
 * <li>if {@code run} throws an exception, the transaction is rolled back and
 * the exception is rethrown wrapped in a {@code SystemException};</li>
 * <li>if the transaction is marked rollback-only, it is rolled back and the
 * result of {@code run} is returned;</li>
 * <li>otherwise the transaction is committed and the result of {@code run}
 * is returned.</li>
 * </ul>
 * <p>In all cases the session is stopped before {@code execute} returns.</p>
 *
 * <p>The {@code SessionRunner} implementations that run a
 * {@code TransactionRunnable} extend {@code BaseSessionRunner}, but it can
 * also be subclassed directly:</p>
 *
 * <blockquote><pre>
 * String result = new BaseSessionRunner&lt;String&gt;("MY_CONTEXT_NAME") {
 *   protected String run(Connection connection, Object... arguments) throws SQLException {
 *     PreparedStatement ps = connection.prepareStatement("select name from person where id = ?");
 *     String result = null;
 *     try {
 *       ps.setInt(1, (Integer)arguments[0]);
 *       ResultSet rs = ps.executeQuery();
 *       if (rs.next()) {
 *         result = rs.getString(1);
 *       }
 *       rs.close();
 *     } finally {
 *       ps.close();
 *     }
 *     return result;
 *   }
 * }.execute(55);
 * </pre></blockquote>
 *
 * @param <T> the type of the result of the {@code run} method
 * @since 1.0.0
 */
public abstract class BaseSessionRunner<T> implements SessionRunner<T>, SessionRunnerExt<T> {

    /**
     * Holds the current session context.
     */
    private SessionContext sessionContext;

    private SessionPolicy sessionPolicy;

    /**
     * Creates a {@code BaseSessionRunner} that starts a new session in the
     * default session context.
     *
     * @since 1.0.0
     */
    public BaseSessionRunner() {
        this(SessionContext.DEFAULT_CONTEXT_NAME);
    }

    /**
     * Creates a {@code BaseSessionRunner} that starts or joins a session in the
     * default session context, depending on the session policy.
     *
     * @param sessionPolicy the session policy
     * @see SessionPolicy
     * @since 1.1.0
     */
    public BaseSessionRunner(SessionPolicy sessionPolicy) {
        this(SessionContext.DEFAULT_CONTEXT_NAME, sessionPolicy);
    }

    /**
     * Creates a {@code BaseSessionRunner} that starts a new session in the
     * session context with the given name.
     *
     * @param contextName the context name
     * @since 1.0.0
     */
    public BaseSessionRunner(String contextName) {
        this(contextName, SessionPolicy.MUST_START_NEW_SESSION);
    }

    /**
     * Creates a {@code BaseSessionRunner} that starts or joins a session in the
     * session context with the given name, depending on the session policy.
     *
     * @param contextName   the context name
     * @param sessionPolicy the session policy
     * @see SessionPolicy
     * @since 1.1.0
     */
    public BaseSessionRunner(String contextName, SessionPolicy sessionPolicy) {
        sessionContext = SessionContextFactory.getContext(contextName);
        this.sessionPolicy = sessionPolicy;
    }

    /**
     * @see SessionRunner#execute(Object...)
     * @since 1.0.0
     */
    public T execute(Object... arguments) throws SystemException {
        return execute(TransactionManagementType.NONE, arguments);
    }

    /**
     * @see SessionRunnerExt#executeBeanManaged(Object...)
     * @since 1.1.0
     */
    public T executeBeanManaged(Object... arguments) throws SystemException {
        return execute(TransactionManagementType.BEAN, arguments);
    }

    /**
     * @see SessionRunnerExt#executeContainerManaged(Object...)
     * @since 1.1.0
     */
    public T executeContainerManaged(Object... arguments) throws SystemException {
        return execute(TransactionManagementType.CONTAINER, arguments);
    }

    protected T execute(TransactionManagementType transactionManagementType, Object... arguments) throws SystemException {
        T result;
        if (transactionManagementType == TransactionManagementType.NONE) {
            ((SessionContextExt) sessionContext).startSession(sessionPolicy);
        } else {
            if (sessionContext instanceof SessionContextExt) {
                ((SessionContextExt) sessionContext).startSession(transactionManagementType, sessionPolicy);
            } else {
                throw new SystemException("SessionContext does not support transaction management type");
            }
        }
        try {
            sessionContext.getUserTransaction().begin();
            try {
                result = run(sessionContext.getConnection(), arguments);
            } catch (Throwable e) {
                try {
                    sessionContext.getUserTransaction().rollback();
                } catch (SystemException se) {
                    // ignore - nothing we can do about
                }
                throw new SystemException(e);
            }
            if (sessionContext.getUserTransaction().isRollbackOnly()) {
                sessionContext.getUserTransaction().rollback();
            } else {
                try {
                    sessionContext.getUserTransaction().commit();
                } catch (RollbackException re) {
                    // can't happen
                }
            }
        } finally {
            sessionContext.stopSession();
        }
        return result;
    }

    /**
     * Runs the code that needs to execute within the transaction.
     * <p>
     * Subclasses implement this method. It is called once for each call to
     * {@code execute}.
     *
     * @param connection the database connection of the current thread's session
     * @param arguments  the arguments passed to {@code execute}
     * @return the result returned by {@code execute}
     * @throws SQLException if a database error occurs; this (like any other
     *                      exception thrown by this method) causes the current
     *                      transaction to be rolled back
     */
    protected abstract T run(Connection connection, Object... arguments) throws SQLException;
}
