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
 * Code that runs in a transaction, executed by a {@code SessionRunner}.
 *
 * <p>Typical usage:</p>
 *
 * <blockquote><pre>
 * TransactionRunnable&lt;Void&gt; runnable = new TransactionRunnable&lt;Void&gt;() {
 *   public Void run(Connection connection, Object... arguments) throws SQLException {
 *     List&lt;Person&gt; personList = (List&lt;Person&gt;)arguments[0];
 *     PreparedStatement ps = connection.prepareStatement("...");
 *     ...
 *     return null;
 *   }
 * };
 * </pre></blockquote>
 *
 * @param <T> the result type of {@code run}; use {@code Void} if it returns
 *            no result
 * @see SessionRunner
 * @since 1.0.0
 */
public interface TransactionRunnable<T> {

    /**
     * Runs the transactional code. Called by a {@code SessionRunner}.
     *
     * @param connection the database connection of the current session
     * @param arguments  the arguments passed to the session runner's {@code execute} method
     * @return the result returned by the session runner
     * @throws SQLException if a database error occurs; this (like any other
     *                      exception thrown by this method) causes the
     *                      transaction to be rolled back
     * @see SessionRunner
     * @since 1.0.0
     */
    T run(Connection connection, Object... arguments) throws SQLException;

}
