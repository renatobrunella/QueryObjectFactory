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
 * {@code SessionRunner} implementation that runs a {@code TransactionRunnable}
 * in a session and retries it if it fails.
 * <p>
 * Calling {@code execute} starts a new session (or joins an existing one,
 * depending on the session policy), calls the {@code run} method of the
 * {@code TransactionRunnable}, and commits the transaction if it succeeds or
 * rolls it back if it fails. A failed attempt is retried up to
 * {@code numberOfRetries} times, so the runnable is called at most
 * {@code numberOfRetries + 1} times. If {@code delayInMilliSeconds} is greater
 * than zero, the runner waits that long before each retry.
 *
 * <p>Typical usage:</p>
 *
 * <blockquote><pre>
 * List&lt;Person&gt; personList = ...
 * PersonUpdaterRunnable runnable = new PersonUpdaterRunnable();
 * Integer numberOfUpdates =
 *   new RetrySessionRunner&lt;Integer&gt;(runnable, "MY_CONTEXT_NAME", 3).execute(personList);
 * </pre></blockquote>
 *
 * @param <T> the result type of the {@code TransactionRunnable}; use
 *            {@code Void} if it returns no result
 * @see SessionRunner
 * @since 1.0.0
 */
public class RetrySessionRunner<T> extends BaseSessionRunner<T> {

    private int numberOfRetries;
    private long delayInMilliSeconds;
    private TransactionRunnable<T> runnable;

    /**
     * Creates a {@code RetrySessionRunner} that starts a new session in the
     * default session context and does not wait between retries.
     *
     * @param runnable        the {@code TransactionRunnable} to run
     * @param numberOfRetries the maximum number of retries
     * @since 1.0.0
     */
    public RetrySessionRunner(TransactionRunnable<T> runnable, int numberOfRetries) {
        this(runnable, numberOfRetries, 0);
    }

    /**
     * Creates a {@code RetrySessionRunner} that starts or joins a session in
     * the default session context, depending on the session policy, and does
     * not wait between retries.
     *
     * @param runnable        the {@code TransactionRunnable} to run
     * @param numberOfRetries the maximum number of retries
     * @param sessionPolicy   the session policy
     * @since 1.1.0
     */
    public RetrySessionRunner(TransactionRunnable<T> runnable, int numberOfRetries, SessionPolicy sessionPolicy) {
        this(runnable, numberOfRetries, 0, sessionPolicy);
    }

    /**
     * Creates a {@code RetrySessionRunner} that starts a new session in the
     * default session context.
     *
     * @param runnable            the {@code TransactionRunnable} to run
     * @param numberOfRetries     the maximum number of retries
     * @param delayInMilliSeconds the delay between retries in milliseconds
     * @since 1.0.0
     */
    public RetrySessionRunner(TransactionRunnable<T> runnable, int numberOfRetries, long delayInMilliSeconds) {
        this(runnable, SessionContext.DEFAULT_CONTEXT_NAME, numberOfRetries, delayInMilliSeconds);
    }

    /**
     * Creates a {@code RetrySessionRunner} that starts or joins a session in
     * the default session context, depending on the session policy.
     *
     * @param runnable            the {@code TransactionRunnable} to run
     * @param numberOfRetries     the maximum number of retries
     * @param delayInMilliSeconds the delay between retries in milliseconds
     * @param sessionPolicy       the session policy
     * @since 1.1.0
     */
    public RetrySessionRunner(TransactionRunnable<T> runnable, int numberOfRetries, long delayInMilliSeconds, SessionPolicy sessionPolicy) {
        this(runnable, SessionContext.DEFAULT_CONTEXT_NAME, numberOfRetries, delayInMilliSeconds, sessionPolicy);
    }

    /**
     * Creates a {@code RetrySessionRunner} that starts a new session in the
     * session context with the given name and does not wait between retries.
     *
     * @param runnable        the {@code TransactionRunnable} to run
     * @param contextName     the context name
     * @param numberOfRetries the maximum number of retries
     * @since 1.0.0
     */
    public RetrySessionRunner(TransactionRunnable<T> runnable, String contextName, int numberOfRetries) {
        this(runnable, contextName, numberOfRetries, 0);
    }

    /**
     * Creates a {@code RetrySessionRunner} that starts or joins a session in
     * the session context with the given name, depending on the session
     * policy, and does not wait between retries.
     *
     * @param runnable        the {@code TransactionRunnable} to run
     * @param contextName     the context name
     * @param numberOfRetries the maximum number of retries
     * @param sessionPolicy   the session policy
     * @since 1.1.0
     */
    public RetrySessionRunner(TransactionRunnable<T> runnable, String contextName, int numberOfRetries, SessionPolicy sessionPolicy) {
        this(runnable, contextName, numberOfRetries, 0, sessionPolicy);
    }

    /**
     * Creates a {@code RetrySessionRunner} that starts a new session in the
     * session context with the given name.
     *
     * @param runnable            the {@code TransactionRunnable} to run
     * @param contextName         the context name
     * @param numberOfRetries     the maximum number of retries
     * @param delayInMilliSeconds the delay between retries in milliseconds
     * @since 1.0.0
     */
    public RetrySessionRunner(TransactionRunnable<T> runnable, String contextName, int numberOfRetries, long delayInMilliSeconds) {
        super(contextName);
        this.runnable = runnable;
        this.numberOfRetries = numberOfRetries;
        this.delayInMilliSeconds = delayInMilliSeconds;
    }

    /**
     * Creates a {@code RetrySessionRunner} that starts or joins a session in
     * the session context with the given name, depending on the session policy.
     *
     * @param runnable            the {@code TransactionRunnable} to run
     * @param contextName         the context name
     * @param numberOfRetries     the maximum number of retries
     * @param delayInMilliSeconds the delay between retries in milliseconds
     * @param sessionPolicy       the session policy
     * @since 1.1.0
     */
    public RetrySessionRunner(TransactionRunnable<T> runnable, String contextName, int numberOfRetries, long delayInMilliSeconds, SessionPolicy sessionPolicy) {
        super(contextName, sessionPolicy);
        this.runnable = runnable;
        this.numberOfRetries = numberOfRetries;
        this.delayInMilliSeconds = delayInMilliSeconds;
    }

    /**
     * Runs the {@code TransactionRunnable} in a transaction, retrying on failure.
     * <p>
     * An attempt fails if it throws a {@code SystemException}, for example
     * because the runnable threw an exception. Failed attempts are retried up
     * to {@code numberOfRetries} times; if the last attempt also fails, its
     * exception is rethrown.
     *
     * @see SessionRunner#execute(Object[])
     */
    @Override
    public T execute(Object... arguments) throws SystemException {
        T result = null;
        int tries = 0;
        boolean success = false;
        while (!success && tries++ <= numberOfRetries) {
            try {
                result = super.execute(arguments);
                success = true;
            } catch (SystemException e) {
                if (tries > numberOfRetries) {
                    throw e;
                }
                if (delayInMilliSeconds > 0) {
                    try {
                        Thread.sleep(delayInMilliSeconds);
                    } catch (InterruptedException interrupted) {
                        // stop retrying, keep the interrupt for the caller
                        Thread.currentThread().interrupt();
                        throw e;
                    }
                }
            }
        }
        return result;
    }

    @Override
    protected T run(Connection connection, Object... arguments) throws SQLException {
        return runnable.run(connection, arguments);
    }
}
