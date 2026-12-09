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
 * Extension of {@code SessionRunner} that adds methods to run code with
 * bean-managed or container-managed transactions.
 *
 * @param <T> the result type of the executed code; use {@code Void} if it
 *            returns no result
 * @see SessionRunner
 * @since 1.1.0
 */
public interface SessionRunnerExt<T> extends SessionRunner<T> {

    /**
     * Starts or joins a session and runs the code using container-managed
     * transactions.
     * <p>
     * Commit and rollback of the transaction are left to the container.
     *
     * @param arguments the arguments passed to the executed code
     * @return the result of the executed code
     * @throws SystemException if the executed code throws an exception or an
     *                         unexpected error occurs
     * @since 1.1.0
     */
    T executeContainerManaged(Object... arguments) throws SystemException;

    /**
     * Starts or joins a session and runs the code using bean-managed
     * transactions.
     * <p>
     * If the code throws an exception or the transaction is marked
     * rollback-only, the transaction is rolled back; otherwise it is committed.
     *
     * @param arguments the arguments passed to the executed code
     * @return the result of the executed code
     * @throws SystemException if the executed code throws an exception or an
     *                         unexpected error occurs
     * @since 1.1.0
     */
    T executeBeanManaged(Object... arguments) throws SystemException;

}
