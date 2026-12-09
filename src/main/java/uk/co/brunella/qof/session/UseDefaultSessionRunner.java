/*
 * Copyright 2010 brunella ltd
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
 * Specifies that a query object method is executed by a {@code DefaultSessionRunner}.
 *
 * <blockquote><pre>
 * &#64;UseSessionContext(name = "PERSON_CONTEXT")
 * public interface PersonQuery extends BaseQuery {
 *   &#64;Query(sql = "select id {%%.id}, name {%%.name} from person where id = {%1}")
 *   <b>&#64;UseDefaultSessionRunner</b>
 *   Person getPerson(int id) throws SQLException;
 * }
 * </pre></blockquote>
 * Method {@code getPerson()} is annotated with {@code @UseDefaultSessionRunner}.
 * The code
 * <blockquote><pre>
 * ...
 * PersonQuery dao = QueryObjectFactory.createQueryObject(PersonQuery.class);
 * Person person = dao.getPerson(1);
 * ...
 * </pre></blockquote>
 * <p>
 * is equivalent to this code without the annotation:
 *
 * <blockquote><pre>
 * ...
 * final int id = 1;
 * Person person = DefaultSessionRunner.execute(new TransactionRunnable&lt;Person&gt;() {
 *     public Person run(Connection connection, Object... arguments) throws SQLException {
 *       PersonQuery dao = QueryObjectFactory.createQueryObject(PersonQuery.class);
 *       return dao.getPerson(id);
 *     }
 *   }, "PERSON_CONTEXT", SessionPolicy.CAN_JOIN_EXISTING_SESSION);
 * ...
 * </pre></blockquote>
 * <p>
 * A query object interface with methods annotated with {@code UseDefaultSessionRunner}
 * must itself be annotated with {@code UseSessionContext}.
 * <p>
 * The session policy and transaction management type can be set in the annotation.
 *
 * @see UseSessionContext
 * @see DefaultSessionRunner
 * @since 1.1.0
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@Documented
public @interface UseDefaultSessionRunner {

    /**
     * The session policy used by the {@code DefaultSessionRunner}.
     * <p>
     * The default is {@code CAN_JOIN_EXISTING_SESSION}.
     *
     * @return the session policy
     * @see SessionPolicy
     */
    SessionPolicy sessionPolicy() default SessionPolicy.CAN_JOIN_EXISTING_SESSION;

    /**
     * The transaction management type used by the {@code DefaultSessionRunner}.
     * <p>
     * The default is {@code NONE}.
     *
     * @return the transaction management type
     * @see TransactionManagementType
     */
    TransactionManagementType transactionManagementType() default TransactionManagementType.NONE;
}
