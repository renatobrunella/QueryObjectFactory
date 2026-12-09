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
package uk.co.brunella.qof;

/**
 * Expands a single {@code ?} placeholder into several placeholders for dynamic SQL,
 * for example for {@code in} lists built from array parameters.
 *
 * @since 1.1.0
 */
public class ParameterReplacer {

    ParameterReplacer() {
    }

    /**
     * Returns a copy of an SQL statement in which the {@code index}-th {@code ?} placeholder
     * is replaced with {@code numArgs} placeholders joined by {@code separator}.
     *
     * <p>Placeholders inside block comments are not counted, but placeholders inside string
     * literals or line comments are. If the statement has fewer than {@code index}
     * placeholders, it is returned unchanged.
     *
     * @param sql       the SQL statement
     * @param index     the one-based index of the placeholder to replace
     * @param numArgs   total number of placeholders to replace it with
     * @param separator the separator inserted between the placeholders
     * @return the SQL statement with the additional placeholders
     */
    public static String replace(String sql, int index, int numArgs, String separator) {
        StringBuilder sb = new StringBuilder(sql.length() + (numArgs - 1) * 2);
        int currentIndex = 0;
        boolean replaced = false;
        int i = 0;
        while (i < sql.length()) {
            char c = sql.charAt(i);
            sb.append(c);
            if (!replaced) {
                if (c == '/' && i + 1 < sql.length() && sql.charAt(i + 1) == '*') {
                    // skip until end of comment
                    i += 2;
                    sb.append('*');
                    while (i < sql.length()) {
                        c = sql.charAt(i);
                        sb.append(c);
                        if (c == '*' && i + 1 < sql.length() && sql.charAt(i + 1) == '/') {
                            sb.append('/');
                            i++;
                            break;
                        }
                        i++;
                    }
                }
                if (c == '?') {
                    currentIndex++;
                    if (index == currentIndex) {
                        for (int j = 0; j < numArgs - 1; j++) {
                            sb.append(separator).append('?');
                        }
                        replaced = true;
                    }
                }
            }
            i++;
        }
        return sb.toString();
    }

}
