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
package uk.co.brunella.qof.session;

import java.lang.annotation.*;

/**
 * Specifies that a query object gets its connection from a session context.
 * <p>
 * The annotation names the session context that the query object's generated
 * {@code getConnection()} method uses.
 *
 * <blockquote><pre>
 * &#64;UseSessionContext(name = "PERSON_CONTEXT")
 * public interface PersonQuery extends BaseQuery {
 *   &#64;Query(sql = "select id {%%.id,%%*}, name {%%.name} from person where id = {%1}")
 *   Map&lt;Integer, Person&gt; getPerson(int id);
 * }
 * </pre></blockquote>
 *
 * <p>This specifies that the session context with the name "PERSON_CONTEXT"
 * is used. The generated {@code getConnection()} method looks similar to this:
 *
 * <blockquote><pre>
 * public Connection getConnection() {
 *   return SessionContextFactory.getContext("PERSON_CONTEXT").getConnection();
 * }
 * </pre></blockquote>
 *
 * @see SessionContext
 * @see SessionContextFactory
 * @since 1.0.0
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Documented
public @interface UseSessionContext {
    /**
     * The name of the session context.
     * <p>
     * Defaults to {@link SessionContext#DEFAULT_CONTEXT_NAME}.
     *
     * @return the session context name
     */
    String name() default SessionContext.DEFAULT_CONTEXT_NAME;
}
