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
import uk.co.brunella.qof.session.UseSessionContext;

import static uk.co.brunella.qof.codegen.Constants.*;

/**
 * Default customizer used when no customizer is set.
 *
 * @see Customizer
 */
public class DefaultCustomizer implements Customizer {
    /**
     * Returns the {@code List} implementation type used for {@code List} results.
     *
     * @return {@code ArrayList} type
     * @see java.util.List
     */
    public Type getListType() {
        return TYPE_ArrayList;
    }

    /**
     * Returns the {@code Map} implementation type used for {@code Map} results.
     *
     * @return {@code HashMap} type
     * @see java.util.Map
     */
    public Type getMapType() {
        return TYPE_HashMap;
    }

    /**
     * Returns the {@code Set} implementation type used for {@code Set} results.
     *
     * @return {@code HashSet} type
     * @see java.util.Set
     */
    public Type getSetType() {
        return TYPE_HashSet;
    }

    /**
     * Returns the class name of the generated query object class.
     *
     * @param queryDefinitionClass query definition class or interface
     * @return the name of the query definition class with {@code $Impl} appended
     * @see Customizer#getClassName(Class)
     */
    public String getClassName(Class<?> queryDefinitionClass) {
        return queryDefinitionClass.getName() + "$Impl";
    }

    /**
     * Returns the customizer that implements the connection methods of the query object.
     *
     * <p> Returns a {@code SessionContextConnectionFactoryCustomizer} if the query definition
     * class is annotated with {@code UseSessionContext}, otherwise a
     * {@code DefaultConnectionFactoryCustomizer}.
     *
     * @param queryDefinitionClass query definition class or interface
     * @return a connection factory customizer
     * @see Customizer#getConnectionFactoryCustomizer(Class)
     * @see ConnectionFactoryCustomizer
     */
    public ConnectionFactoryCustomizer getConnectionFactoryCustomizer(Class<?> queryDefinitionClass) {
        if (queryDefinitionClass.isAnnotationPresent(UseSessionContext.class)) {
            return new SessionContextConnectionFactoryCustomizer();
        } else {
            return new DefaultConnectionFactoryCustomizer();
        }
    }

}
