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
package uk.co.brunella.qof.parser;

/**
 * Parameter definition embedded in an SQL statement.
 */
public interface ParameterDefinition extends Definition {

    /**
     * Returns the SQL parameter names (for callable statements).
     *
     * @return array of SQL parameter names, or {@code null} if there are none
     */
    String[] getNames();

    /**
     * Returns the chain of field names if the parameter is a Java Bean.
     *
     * @return names of the fields in a Java Bean parameter, or {@code null}
     */
    String[] getFields();

    /**
     * Returns the SQL parameter indexes.
     *
     * @return array of SQL parameter indexes, or {@code null} if there are none
     */
    int[] getIndexes();

    /**
     * Returns the 1-based index of the parameter in the query method, or -1 if the parameter
     * is referenced by name.
     *
     * @return parameter index in the query method
     */
    int getParameter();

    /**
     * Returns the name of the parameter in the query method, or {@code null} if the parameter
     * is referenced by index.
     *
     * @return parameter name in the query method
     */
    String getParameterName();

    /**
     * Returns the mapping type of the parameter ({@code string}, {@code int}, etc.), or {@code null}
     * if no type is defined.
     *
     * @return the mapping type
     */
    String getType();

    /**
     * Returns the separator placed between the expanded placeholders of an array parameter.
     *
     * @return parameter separator, or {@code null} if none is defined
     */
    String getParameterSeparator();
}
