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
 * Defines a call method. Call methods call stored procedures or functions.
 *
 * <blockquote><pre>
 * &#64;Call(sql = "{ {%%} = call numberOfPersons({%1}) }")
 * int numberOfPersons(String name);
 * </pre></blockquote>
 *
 * <p> {@code {%%}} defines a result mapping to the primitive return type {@code int}
 * <p> {@code {%1}} defines a parameter mapping to the {@code String} parameter {@code name}
 *
 * @see SqlParser
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@Documented
public @interface Call {
    /**
     * Returns the SQL call statement with embedded parameter and result definitions.
     *
     * @return SQL statement
     * @see SqlParser
     */
    String sql();

    /**
     * Returns the class that declares the static factory method used to create result objects.
     *
     * <p> If set, result objects are created by calling the public static method
     * {@link #factoryMethod()} of this class instead of a constructor. The default
     * {@code Object.class} means that no factory method is used.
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
}
