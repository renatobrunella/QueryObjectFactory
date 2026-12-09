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
package uk.co.brunella.qof.mapping;

import uk.co.brunella.qof.adapter.MappingAdapter;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Mapping of one or more columns of a query result to the return value of a query method.
 */
public interface ResultMapping extends Mapping {

    /**
     * Initializes the mapping.
     *
     * @param type                      mapped Java type
     * @param collectionType            collection type of the method return value, or {@code null}
     * @param beanType                  Java Bean type of the method return value, or {@code null}
     * @param setter                    setter of the Java Bean, or {@code null}
     * @param sqlIndexes                array of SQL indexes
     * @param sqlColumns                array of SQL column names
     * @param adapter                   custom mapping adapter, or {@code null}
     * @param mapKeyType                map key type, or {@code null} if the mapping is not a map key
     * @param constructorParameter      1-based index of the constructor parameter, or {@code null}
     * @param constructor               constructor used to create the result object, or {@code null}
     * @param staticFactoryMethod       static factory method used to create the result object, or {@code null}
     * @param collectionClass           user-defined collection class, or {@code null}
     * @param collectionInitialCapacity initial capacity of the collection
     */
    void setParameters(Class<?> type, Class<?> collectionType, Class<?> beanType, Method setter, int[] sqlIndexes,
                       String[] sqlColumns, MappingAdapter adapter, Class<?> mapKeyType, Integer constructorParameter,
                       Constructor<?> constructor, Method staticFactoryMethod, Class<?> collectionClass, int collectionInitialCapacity);

    /**
     * Returns the mapped Java type.
     *
     * @return mapping type
     */
    Class<?> getType();

    /**
     * Returns the collection type of the method return value, or {@code null} if the method does
     * not return a collection. The type implements {@code Collection}.
     *
     * @return collection type of the method return value
     */
    Class<?> getCollectionType();

    /**
     * Returns the Java Bean type of the method return value, or {@code null} if it is not a Java Bean.
     *
     * @return bean type
     */
    Class<?> getBeanType();

    /**
     * Returns the setter of the Java Bean, or {@code null}.
     *
     * @return setter
     */
    Method getSetter();

    /**
     * Returns an array with the column names in the SQL statement.
     *
     * @return array of SQL column names
     */
    String[] getSqlColumns();

    /**
     * Returns an array with the indexes in the SQL statement.
     *
     * @return array of SQL indexes
     */
    int[] getSqlIndexes();

    /**
     * Returns the custom mapping adapter, or {@code null} if the mapping does not use one.
     *
     * @return mapping adapter
     */
    MappingAdapter getAdapter();

    /**
     * Returns {@code true} if the method returns a collection.
     *
     * @return uses collection type
     */
    boolean usesCollection();

    /**
     * Returns {@code true} if the method return value is a primitive or an atomic value
     * (such as {@code String}) rather than an object created from a Java Bean, constructor or
     * static factory method.
     *
     * @return uses an atomic value
     */
    boolean usesAtomic();

    /**
     * Returns {@code true} if the mapping is the key of a {@code Map}.
     *
     * @return is a map key
     */
    boolean isMapKey();

    /**
     * Returns the key type of the returned map, or {@code null} if the mapping is not a map key.
     *
     * @return map key type
     */
    Class<?> getMapKeyType();

    /**
     * Returns the 1-based index of the constructor parameter, or {@code null}.
     *
     * @return constructor parameter index
     */
    Integer getConstructorParameter();

    /**
     * Returns the constructor used to create the result object, or {@code null}.
     *
     * @return constructor
     */
    Constructor<?> getConstructor();

    /**
     * Returns the static factory method used to create the result object, or {@code null}.
     *
     * @return static factory method
     */
    Method getStaticFactoryMethod();

    /**
     * Returns the user-defined collection class, or {@code null}.
     *
     * @return collection class
     */
    Class<?> getCollectionClass();

    /**
     * Returns the initial capacity of the collection.
     *
     * @return initial collection capacity
     */
    int getInitialCollectionCapacity();
}
