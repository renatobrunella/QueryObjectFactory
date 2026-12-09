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
 * Thrown by session contexts, user transactions and session runners when an
 * unexpected error occurs, for example when a connection cannot be obtained or
 * a commit fails.
 * <p>
 * Session runners also wrap any exception thrown by the code they execute in a
 * {@code SystemException}.
 *
 * @since 1.0.0
 */
public class SystemException extends Exception {

    private static final long serialVersionUID = -6158015852271864712L;

    /**
     * Constructs a SystemException object.
     *
     * @since 1.0.0
     */
    public SystemException() {
        super();
    }

    /**
     * Constructs a SystemException object.
     *
     * @param cause the cause
     * @since 1.0.0
     */
    public SystemException(Throwable cause) {
        super(cause);
    }

    /**
     * Constructs a SystemException object.
     *
     * @param message the error message
     * @since 1.0.0
     */
    public SystemException(String message) {
        super(message);
    }

    /**
     * Constructs a SystemException object.
     *
     * @param message the error message
     * @param cause   the cause
     * @since 1.0.0
     */
    public SystemException(String message, Throwable cause) {
        super(message, cause);
    }
}
