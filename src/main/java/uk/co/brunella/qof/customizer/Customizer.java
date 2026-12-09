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
package uk.co.brunella.qof.customizer;

import org.objectweb.asm.Type;

/**
 * Customizes the generation of query object classes.
 * <p>
 * Set a customizer with {@code QueryObjectFactory.setCustomizer(Customizer)}.
 *
 * @see DefaultCustomizer
 */
public interface Customizer {
    /**
     * Returns the {@code List} implementation type used for {@code List} results.
     * The class needs a no-argument constructor and, if an initial capacity is specified,
     * a constructor that takes the initial capacity as an {@code int}.
     *
     * @return list implementation type
     * @see java.util.List
     */
    Type getListType();

    /**
     * Returns the {@code Set} implementation type used for {@code Set} results.
     * The class needs a no-argument constructor and, if an initial capacity is specified,
     * a constructor that takes the initial capacity as an {@code int}.
     *
     * @return set implementation type
     * @see java.util.Set
     */
    Type getSetType();

    /**
     * Returns the {@code Map} implementation type used for {@code Map} results.
     * The class needs a no-argument constructor and, if an initial capacity is specified,
     * a constructor that takes the initial capacity as an {@code int}.
     *
     * @return map implementation type
     * @see java.util.Map
     */
    Type getMapType();

    /**
     * Returns the fully qualified class name of the generated query object class.
     * <p>
     * If the class is in the same package as the query definition class, it is defined
     * in that package and class loader. Otherwise it is defined in a child class loader
     * of the query definition class's class loader and cannot access package-private
     * members of the query definition class or interface.
     *
     * @param queryDefinitionClass query definition class or interface
     * @return class name of the query object class
     */
    String getClassName(Class<?> queryDefinitionClass);

    /**
     * Returns the customizer that defines how the query object obtains its database connection.
     *
     * @param queryDefinitionClass query definition class or interface
     * @return connection factory customizer instance
     */
    ConnectionFactoryCustomizer getConnectionFactoryCustomizer(Class<?> queryDefinitionClass);
}
