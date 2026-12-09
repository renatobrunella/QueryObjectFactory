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

/**
 * Allows an application to manage transaction boundaries explicitly.
 *
 * <p>The {@code UserTransaction} of the current thread's session is obtained
 * from the session context:</p>
 *
 * <blockquote><pre>
 * UserTransaction trx = SessionContextFactory.getContext().getUserTransaction();
 * </pre></blockquote>
 *
 * <p>If the session has been joined (see {@link SessionPolicy}), only the
 * participant that started the session ends the transaction: in a joined
 * session {@code begin} and {@code commit} have no effect, and
 * {@code rollback} marks the transaction rollback-only.</p>
 *
 * @see SessionContext#getUserTransaction()
 * @see SessionContextFactory
 * @since 1.0.0
 */
public interface UserTransaction {

    /**
     * Begins a new transaction for the current thread's session.
     *
     * @throws SystemException       if an unexpected error occurs
     * @throws IllegalStateException if the transaction has already begun
     * @since 1.0.0
     */
    void begin() throws SystemException;

    /**
     * Commits the transaction of the current thread's session.
     * <p>
     * If the transaction is marked rollback-only, it is rolled back instead
     * and a {@code RollbackException} is thrown. Afterwards the session has no
     * active transaction until {@code begin} is called again.
     *
     * @throws SystemException       if an unexpected error occurs, for example if the
     *                               commit fails
     * @throws RollbackException     if the transaction was rolled back rather than committed
     * @throws IllegalStateException if the transaction has not begun
     * @since 1.0.0
     */
    void commit() throws SystemException, RollbackException;

    /**
     * Rolls back the transaction of the current thread's session.
     * <p>
     * Afterwards the session has no active transaction until {@code begin} is
     * called again.
     *
     * @throws SystemException       if an unexpected error occurs, for example if the
     *                               rollback fails
     * @throws IllegalStateException if the transaction has not begun
     * @since 1.0.0
     */
    void rollback() throws SystemException;

    /**
     * Marks the transaction of the current thread's session so that its only
     * possible outcome is a rollback.
     *
     * @throws SystemException       if an unexpected error occurs
     * @throws IllegalStateException if the transaction has not begun
     * @since 1.0.0
     */
    void setRollbackOnly() throws SystemException;

    /**
     * Returns whether the transaction of the current thread's session is
     * marked rollback-only.
     *
     * @return {@code true} if the transaction can only be rolled back
     * @throws IllegalStateException if the transaction has not begun
     * @since 1.0.0
     */
    boolean isRollbackOnly();
}
