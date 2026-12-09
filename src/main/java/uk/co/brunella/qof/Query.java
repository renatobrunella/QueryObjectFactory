/*
 * Copyright 2007 - 2011 brunella ltd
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
 * Defines a query method. Query methods normally use SQL select statements.
 *
 * <blockquote><pre>
 * &#64;Query(sql = "select id {int%%1}, name {%%.name} from person where id = {%1}")
 * Person getPerson(int id);
 *
 * &#64;Query(sql = "select id {%%.id,%%*}, name {%%.name} from person where id = {%1}")
 * Map&lt;Integer, Person&gt; getPersonMap(int id);
 * </pre></blockquote>
 *
 * <p> {@code {%%.name}} defines a result mapping to the setter {@code setName} of {@code Person}
 * <br> {@code {%%*}} defines the map key of the returned {@code Map}, here the {@code id} column
 * <br> {@code {int%%1}} defines a result mapping to the first parameter of the
 * constructor of {@code Person}
 * <br> {@code {%1}} defines a parameter mapping to the primitive type parameter {@code id}
 *
 * <p> The query method can return:
 * <ul>
 * <li> an atomic value type such as {@code int}, {@code Double} or {@code String}</li>
 * <li> a Java bean with JavaBean-style getters and setters</li>
 * <li> a value object mapped with a custom mapping adapter</li>
 * <li> a {@code List} whose element type is one of the above types</li>
 * <li> a {@code Set} whose element type is one of the above types</li>
 * <li> a {@code Map} whose value type is one of the above types and whose key type is
 * an atomic value type or a value object mapped with a custom mapping adapter</li>
 * </ul>
 *
 * @see SqlParser
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@Documented
public @interface Query {
    /**
     * Returns the SQL statement with embedded parameter and result definitions.
     *
     * @return SQL statement
     * @see SqlParser
     */
    String sql();

    /**
     * Returns the class that declares the static factory method used to create result objects.
     *
     * <p> If set, result objects are created by calling the public static method
     * {@link #factoryMethod()} of this class instead of a constructor. Constructor parameter
     * definitions such as {@code {int%%1}} are passed as arguments to the factory method and
     * must specify a mapping type. The default {@code Object.class} means that no factory
     * method is used.
     *
     * @return the static factory class
     */
    Class<?> factoryClass() default Object.class;

    /**
     * Returns the name of the static factory method in {@link #factoryClass()}.
     *
     * @return the static factory method name
     */
    String factoryMethod() default "";

    /**
     * Returns the concrete collection class used for the result.
     *
     * <p> The class must not be an interface or abstract and must be assignable to the
     * return type of the method. The default {@code Object.class} means that the collection
     * type is defined by the {@code Customizer}.
     *
     * @return the collection class
     */
    Class<?> collectionClass() default Object.class;

    /**
     * Returns the initial capacity of the result collection.
     * <p>
     * Set to 0 to use the default capacity. A non-zero value requires the collection class to
     * have a constructor that takes the initial capacity as an {@code int}.
     *
     * @return initial capacity
     */
    int collectionInitialCapacity() default 0;
}
