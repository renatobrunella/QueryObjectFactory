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
package uk.co.brunella.qof.exception;

import uk.co.brunella.qof.parser.SqlParser;

/**
 * Thrown by the {@code SqlParser} if a SQL statement contains invalid parameter or result definitions.
 * <p>
 * The exception records the position and length of the invalid part of the SQL statement.
 *
 * @see SqlParser
 */
public class SqlParserException extends RuntimeException {

    private static final long serialVersionUID = -4719857605238942051L;

    private int start;
    private int length;

    /**
     * Creates an {@code SqlParserException}.
     *
     * @param message the error message
     * @param start   start position of the error in the SQL statement
     * @param length  length of the erroneous part of the SQL statement
     */
    public SqlParserException(String message, int start, int length) {
        super(message);
        this.start = start;
        this.length = length;
    }

    /**
     * Returns the start position of the error in the SQL statement.
     *
     * @return start position
     */
    public int getStart() {
        return start;
    }

    /**
     * Returns the length of the erroneous part of the SQL statement.
     *
     * @return length
     */
    public int getLength() {
        return length;
    }

}
