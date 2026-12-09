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

import uk.co.brunella.qof.codegen.ClassGenerator;
import uk.co.brunella.qof.BaseQuery;

/**
 * Customizes how a generated query object implements {@code getConnection()},
 * {@code ungetConnection(Connection)} and {@code setConnection(Connection)}.
 * <p>
 * The emit methods are called during code generation to implement connection
 * handling in the generated query object class. This allows query objects to
 * obtain the database connection from different sources.
 */
public interface ConnectionFactoryCustomizer {

    /**
     * Adds any fields the connection methods need to the generated query object class.
     *
     * @param queryDefinitionClass the annotated query definition class
     * @param superClass           the superclass of the generated class
     * @param ce                   the class generator
     */
    void emitFields(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce);

    /**
     * Generates the {@code getConnection()} method specified by {@code BaseQuery}.
     *
     * @param queryDefinitionClass the annotated query definition class
     * @param superClass           the superclass of the generated class
     * @param ce                   the class generator
     * @see BaseQuery#getConnection()
     */
    void emitGetConnection(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce);

    /**
     * Generates the {@code ungetConnection(Connection)} method specified by {@code BaseQuery}.
     *
     * @param queryDefinitionClass the annotated query definition class
     * @param superClass           the superclass of the generated class
     * @param ce                   the class generator
     * @see BaseQuery#ungetConnection(java.sql.Connection)
     */
    void emitUngetConnection(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce);

    /**
     * Generates the {@code setConnection(Connection)} method specified by {@code BaseQuery}.
     *
     * @param queryDefinitionClass the annotated query definition class
     * @param superClass           the superclass of the generated class
     * @param ce                   the class generator
     * @see BaseQuery#setConnection(java.sql.Connection)
     */
    void emitSetConnection(Class<?> queryDefinitionClass, Class<?> superClass, ClassGenerator ce);

}
