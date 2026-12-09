/*
 * Copyright 2010 brunella ltd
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

/**
 * Extension of {@code SessionContext} that adds methods to start a session
 * with a given transaction management type or session policy.
 *
 * @since 1.1.0
 */
public interface SessionContextExt extends SessionContext {

    /**
     * Starts a new session for the calling thread using the given transaction
     * management type.
     * <p>
     * Obtains a database connection from the data source and creates a user
     * transaction for the session. The transaction is not begun; call
     * {@code getUserTransaction().begin()} to begin it.
     * <p>
     * The calling thread must call this method (or another {@code startSession}
     * method) before any other method of this session context.
     *
     * @param transactionManagementType the transaction management type
     * @throws SystemException       if an unexpected error occurs, or if the session
     *                               context does not support the transaction management type
     * @throws IllegalStateException if a session is already running in the calling thread
     * @since 1.1.0
     */
    void startSession(TransactionManagementType transactionManagementType) throws SystemException;

    /**
     * Starts or joins a session for the calling thread using the given
     * transaction management type and session policy.
     * <p>
     * If a new session is started, a database connection is obtained from the
     * data source and a user transaction is created for the session. The
     * transaction is not begun; call {@code getUserTransaction().begin()} to
     * begin it. If an existing session is joined, its connection and user
     * transaction are used.
     * <p>
     * The calling thread must call this method (or another {@code startSession}
     * method) before any other method of this session context.
     *
     * @param transactionManagementType the transaction management type
     * @param sessionPolicy             the session policy
     * @throws SystemException       if an unexpected error occurs, or if the session
     *                               context does not support the transaction management type
     * @throws IllegalStateException if the session policy is
     *                               {@code MUST_START_NEW_SESSION} and a session is already
     *                               running, or {@code MUST_JOIN_EXISTING_SESSION} and no
     *                               session is running in the calling thread
     * @since 1.1.0
     */
    void startSession(TransactionManagementType transactionManagementType, SessionPolicy sessionPolicy) throws SystemException;

    /**
     * Starts or joins a session for the calling thread using the given
     * session policy.
     * <p>
     * If a new session is started, a database connection is obtained from the
     * data source and a user transaction is created for the session. The
     * transaction is not begun; call {@code getUserTransaction().begin()} to
     * begin it. If an existing session is joined, its connection and user
     * transaction are used.
     * <p>
     * The calling thread must call this method (or another {@code startSession}
     * method) before any other method of this session context.
     *
     * @param sessionPolicy the session policy
     * @throws SystemException       if an unexpected error occurs
     * @throws IllegalStateException if the session policy is
     *                               {@code MUST_START_NEW_SESSION} and a session is already
     *                               running, or {@code MUST_JOIN_EXISTING_SESSION} and no
     *                               session is running in the calling thread
     * @since 1.1.0
     */
    void startSession(SessionPolicy sessionPolicy) throws SystemException;
}
