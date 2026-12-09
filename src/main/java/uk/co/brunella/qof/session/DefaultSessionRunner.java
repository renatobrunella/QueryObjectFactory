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
 * Default {@code SessionRunner} implementation that runs a
 * {@code TransactionRunnable} in a session.
 * <p>
 * Calling {@code execute} starts a new session (or joins an existing one,
 * depending on the session policy), calls the {@code run} method of the
 * {@code TransactionRunnable}, and commits the transaction if it succeeds or
 * rolls it back if it fails.
 *
 * <p>Typical usage:</p>
 *
 * <blockquote><pre>
 * List&lt;Person&gt; personList = ...
 * PersonUpdaterRunnable runnable = new PersonUpdaterRunnable();
 * Integer numberOfUpdates =
 *   new DefaultSessionRunner&lt;Integer&gt;(runnable, "MY_CONTEXT_NAME").execute(personList);
 * </pre></blockquote>
 *
 * @param <T> the result type of the {@code TransactionRunnable}; use
 *            {@code Void} if it returns no result
 * @see SessionRunner
 * @since 1.0.0
 */
public class DefaultSessionRunner<T> extends BaseSessionRunner<T> {

    private TransactionRunnable<T> runnable;

    /**
     * Creates a {@code DefaultSessionRunner} that starts a new session in the
     * default session context.
     *
     * @param runnable the {@code TransactionRunnable} to run
     * @since 1.0.0
     */
    public DefaultSessionRunner(TransactionRunnable<T> runnable) {
        super();
        this.runnable = runnable;
    }

    /**
     * Creates a {@code DefaultSessionRunner} that starts a new session in the
     * session context with the given name.
     *
     * @param runnable    the {@code TransactionRunnable} to run
     * @param contextName the context name
     * @since 1.0.0
     */
    public DefaultSessionRunner(TransactionRunnable<T> runnable, String contextName) {
        super(contextName);
        this.runnable = runnable;
    }

    /**
     * Creates a {@code DefaultSessionRunner} that starts or joins a session in
     * the default session context, depending on the session policy.
     *
     * @param runnable      the {@code TransactionRunnable} to run
     * @param sessionPolicy the session policy
     * @since 1.1.0
     */
    public DefaultSessionRunner(TransactionRunnable<T> runnable, SessionPolicy sessionPolicy) {
        super(sessionPolicy);
        this.runnable = runnable;
    }

    /**
     * Creates a {@code DefaultSessionRunner} that starts or joins a session in
     * the session context with the given name, depending on the session policy.
     *
     * @param runnable      the {@code TransactionRunnable} to run
     * @param contextName   the context name
     * @param sessionPolicy the session policy
     * @since 1.1.0
     */
    public DefaultSessionRunner(TransactionRunnable<T> runnable, String contextName, SessionPolicy sessionPolicy) {
        super(contextName, sessionPolicy);
        this.runnable = runnable;
    }

    /**
     * Runs a {@code TransactionRunnable} in a new session of the default
     * session context.
     * <p>
     * The transaction is committed if the runnable completes normally, and
     * rolled back if it throws an exception or the transaction is marked
     * rollback-only.
     *
     * @param <T>       the result type
     * @param runnable  the {@code TransactionRunnable} to run
     * @param arguments the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T execute(TransactionRunnable<T> runnable, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable).execute(arguments);
    }

    /**
     * Runs a {@code TransactionRunnable} in a new session of the default
     * session context using bean-managed transactions.
     * <p>
     * The transaction is committed if the runnable completes normally, and
     * rolled back if it throws an exception or the transaction is marked
     * rollback-only.
     * Bean-managed transactions are only supported by session contexts
     * configured with a JNDI data source.
     *
     * @param <T>       the result type
     * @param runnable  the {@code TransactionRunnable} to run
     * @param arguments the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T executeBeanManaged(TransactionRunnable<T> runnable, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable).executeBeanManaged(arguments);
    }

    /**
     * Runs a {@code TransactionRunnable} in a new session of the default
     * session context using container-managed transactions.
     * <p>
     * The runnable is called within a transaction whose commit and rollback
     * are left to the container. Container-managed transactions are only
     * supported by session contexts configured with a JNDI data source.
     *
     * @param <T>       the result type
     * @param runnable  the {@code TransactionRunnable} to run
     * @param arguments the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T executeContainerManaged(TransactionRunnable<T> runnable, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable).executeContainerManaged(arguments);
    }

    /**
     * Runs a {@code TransactionRunnable} in a new session of the session
     * context with the given name.
     * <p>
     * The transaction is committed if the runnable completes normally, and
     * rolled back if it throws an exception or the transaction is marked
     * rollback-only.
     *
     * @param <T>         the result type
     * @param runnable    the {@code TransactionRunnable} to run
     * @param contextName the context name
     * @param arguments   the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T execute(TransactionRunnable<T> runnable, String contextName, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable, contextName).execute(arguments);
    }

    /**
     * Runs a {@code TransactionRunnable} in a new session of the session
     * context with the given name using bean-managed transactions.
     * <p>
     * The transaction is committed if the runnable completes normally, and
     * rolled back if it throws an exception or the transaction is marked
     * rollback-only.
     * Bean-managed transactions are only supported by session contexts
     * configured with a JNDI data source.
     *
     * @param <T>         the result type
     * @param runnable    the {@code TransactionRunnable} to run
     * @param contextName the context name
     * @param arguments   the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T executeBeanManaged(TransactionRunnable<T> runnable, String contextName, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable, contextName).executeBeanManaged(arguments);
    }

    /**
     * Runs a {@code TransactionRunnable} in a new session of the session
     * context with the given name using container-managed transactions.
     * <p>
     * The runnable is called within a transaction whose commit and rollback
     * are left to the container. Container-managed transactions are only
     * supported by session contexts configured with a JNDI data source.
     *
     * @param <T>         the result type
     * @param runnable    the {@code TransactionRunnable} to run
     * @param contextName the context name
     * @param arguments   the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T executeContainerManaged(TransactionRunnable<T> runnable, String contextName, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable, contextName).executeContainerManaged(arguments);
    }


    /**
     * Runs a {@code TransactionRunnable} in a new or existing session of the
     * default session context, depending on the session policy.
     * <p>
     * The transaction is committed if the runnable completes normally, and
     * rolled back if it throws an exception or the transaction is marked
     * rollback-only.
     *
     * @param <T>           the result type
     * @param runnable      the {@code TransactionRunnable} to run
     * @param sessionPolicy the session policy
     * @param arguments     the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T execute(TransactionRunnable<T> runnable, SessionPolicy sessionPolicy, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable, sessionPolicy).execute(arguments);
    }

    /**
     * Runs a {@code TransactionRunnable} in a new or existing session of the
     * default session context, depending on the session policy using bean-
     * managed transactions.
     * <p>
     * The transaction is committed if the runnable completes normally, and
     * rolled back if it throws an exception or the transaction is marked
     * rollback-only.
     * Bean-managed transactions are only supported by session contexts
     * configured with a JNDI data source.
     *
     * @param <T>           the result type
     * @param runnable      the {@code TransactionRunnable} to run
     * @param sessionPolicy the session policy
     * @param arguments     the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T executeBeanManaged(TransactionRunnable<T> runnable, SessionPolicy sessionPolicy, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable, sessionPolicy).executeBeanManaged(arguments);
    }

    /**
     * Runs a {@code TransactionRunnable} in a new or existing session of the
     * default session context, depending on the session policy using
     * container-managed transactions.
     * <p>
     * The runnable is called within a transaction whose commit and rollback
     * are left to the container. Container-managed transactions are only
     * supported by session contexts configured with a JNDI data source.
     *
     * @param <T>           the result type
     * @param runnable      the {@code TransactionRunnable} to run
     * @param sessionPolicy the session policy
     * @param arguments     the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T executeContainerManaged(TransactionRunnable<T> runnable, SessionPolicy sessionPolicy, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable, sessionPolicy).executeContainerManaged(arguments);
    }

    /**
     * Runs a {@code TransactionRunnable} in a new or existing session of the
     * session context with the given name, depending on the session policy.
     * <p>
     * The transaction is committed if the runnable completes normally, and
     * rolled back if it throws an exception or the transaction is marked
     * rollback-only.
     *
     * @param <T>           the result type
     * @param runnable      the {@code TransactionRunnable} to run
     * @param contextName   the context name
     * @param sessionPolicy the session policy
     * @param arguments     the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T execute(TransactionRunnable<T> runnable, String contextName, SessionPolicy sessionPolicy, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable, contextName, sessionPolicy).execute(arguments);
    }

    /**
     * Runs a {@code TransactionRunnable} in a new or existing session of the
     * session context with the given name, depending on the session policy
     * using bean-managed transactions.
     * <p>
     * The transaction is committed if the runnable completes normally, and
     * rolled back if it throws an exception or the transaction is marked
     * rollback-only.
     * Bean-managed transactions are only supported by session contexts
     * configured with a JNDI data source.
     *
     * @param <T>           the result type
     * @param runnable      the {@code TransactionRunnable} to run
     * @param contextName   the context name
     * @param sessionPolicy the session policy
     * @param arguments     the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T executeBeanManaged(TransactionRunnable<T> runnable, String contextName, SessionPolicy sessionPolicy, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable, contextName, sessionPolicy).executeBeanManaged(arguments);
    }

    /**
     * Runs a {@code TransactionRunnable} in a new or existing session of the
     * session context with the given name, depending on the session policy
     * using container-managed transactions.
     * <p>
     * The runnable is called within a transaction whose commit and rollback
     * are left to the container. Container-managed transactions are only
     * supported by session contexts configured with a JNDI data source.
     *
     * @param <T>           the result type
     * @param runnable      the {@code TransactionRunnable} to run
     * @param contextName   the context name
     * @param sessionPolicy the session policy
     * @param arguments     the arguments passed to the runnable
     * @return the result of the runnable
     * @throws SystemException if the runnable throws an exception (which is
     *                         wrapped) or an unexpected error occurs
     * @since 1.1.0
     */
    public static <T> T executeContainerManaged(TransactionRunnable<T> runnable, String contextName, SessionPolicy sessionPolicy, Object... arguments) throws SystemException {
        return new DefaultSessionRunner<>(runnable, contextName, sessionPolicy).executeContainerManaged(arguments);
    }

    @Override
    protected T run(Connection connection, Object... arguments) throws SQLException {
        return runnable.run(connection, arguments);
    }
}
