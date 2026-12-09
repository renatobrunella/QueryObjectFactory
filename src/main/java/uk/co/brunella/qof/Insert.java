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
package uk.co.brunella.qof;

import uk.co.brunella.qof.parser.SqlParser;

import java.lang.annotation.*;

/**
 * Defines an insert method. Insert methods normally use SQL insert statements.
 *
 * <blockquote><pre>
 * &#64;Insert(sql = "insert into person (id, name) values ({%1}, {%2})")
 * void insertPerson(int id, String name);
 * </pre></blockquote>
 *
 * <p> {@code {%1}} defines a parameter mapping to the primitive type parameter {@code id}
 * <p> {@code {%2}} defines a parameter mapping to the {@code String} parameter {@code name}
 *
 * <p> The return type of an insert method is {@code void} or {@code int}. If the parameters are
 * collections, the statement is executed once per element and the return type is {@code void}
 * or {@code int[]}. An {@code int} or {@code int[]} return value contains the insert count of
 * each executed statement:
 *
 * <blockquote><pre>
 * &#64;Insert(sql = "insert into person (id, name) values ({%1}, {%2})")
 * int[] insertPersons(List&lt;Integer&gt; idList, List&lt;String&gt; nameList);
 * </pre></blockquote>
 *
 * @see SqlParser
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@Documented
public @interface Insert {
    /**
     * Returns the SQL statement with embedded parameter definitions.
     *
     * @return SQL statement
     * @see SqlParser
     */
    String sql();
}
