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

import java.lang.reflect.Method;

/**
 * Mapping of a query method parameter to one or more parameters of an SQL statement.
 */
public interface ParameterMapping extends Mapping {

    /**
     * Initializes the mapping.
     *
     * @param index              method parameter index
     * @param type               mapped Java type
     * @param collectionType     collection type of the method parameter, or {@code null}
     * @param beanType           Java Bean type of the method parameter, or {@code null}
     * @param getters            chain of getters to read the value from the Java Bean, or {@code null}
     * @param sqlIndexes         array of SQL indexes
     * @param sqlColumns         array of SQL column names
     * @param adapter            custom mapping adapter, or {@code null}
     * @param usesArray          {@code true} if the parameter is an array
     * @param parameterSeparator separator between the expanded placeholders of an array parameter,
     *                           or {@code null} for a comma
     */
    void setParameters(int index, Class<?> type, Class<?> collectionType, Class<?> beanType, Method[] getters, int[] sqlIndexes,
                       String[] sqlColumns, MappingAdapter adapter, boolean usesArray, String parameterSeparator);

    /**
     * Returns the method parameter index.
     *
     * @return method parameter index
     */
    int getIndex();

    /**
     * Returns the mapped Java type.
     *
     * @return mapping type
     */
    Class<?> getType();

    /**
     * Returns the collection type of the method parameter, or {@code null} if the parameter is
     * not a collection. The type implements {@code Collection}.
     *
     * @return collection type of the method parameter
     */
    Class<?> getCollectionType();

    /**
     * Returns the Java Bean type of the method parameter, or {@code null} if the parameter is not a Java Bean.
     *
     * @return bean type
     */
    Class<?> getBeanType();

    /**
     * Returns the chain of getters that reads the value from the Java Bean, or {@code null}.
     *
     * @return getters
     */
    Method[] getGetters();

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
     * Returns {@code true} if the method parameter is a collection.
     *
     * @return uses collection type
     */
    boolean usesCollection();

    /**
     * Returns {@code true} if the method parameter is a primitive or an atomic value
     * (such as {@code String}) rather than a Java Bean.
     *
     * @return uses an atomic value
     */
    boolean usesAtomic();

    /**
     * Returns {@code true} if the method parameter is an array.
     *
     * @return uses an array
     */
    boolean usesArray();

    /**
     * Returns the separator placed between the expanded SQL placeholders of an array parameter.
     *
     * @return parameter separator, or {@code null} for the default (a comma)
     */
    String getParameterSeparator();
}
