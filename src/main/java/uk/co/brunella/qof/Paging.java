package uk.co.brunella.qof;

import uk.co.brunella.qof.dialect.SQLDialect;

/**
 * Adds paging support to the query methods of a query object.
 *
 * <p>If a query definition extends {@code Paging}, the code generator implements
 * paging for its query methods. Paging is database specific, so an SQL dialect
 * must be set before the query object is created. The SQL select statement should
 * normally have an {@code order by} clause so that the order of the rows is
 * well defined.</p>
 *
 * <pre>
 * public interface PagedQueries extends BaseQuery, <b>Paging</b> {
 *    &#64;Query(sql = "select id {%%.id}, name {%%.name} from person order by name")
 *    List&lt;Person&gt; listPersons() throws SQLException;
 *    ...
 * }
 *
 * // use Oracle
 * QueryObjectFactory.setSQLDialect(new OracleDialect());
 * // create a query object
 * PagedQueries queries = QueryObjectFactory.createQueryObject(PagedQueries.class);
 * // set the database connection
 * queries.setConnection(connection);
 * // set the first row number/offset (zero-based)
 * <b>queries.setFirstResult(10);</b>
 * // set the maximum number of results
 * <b>queries.setMaxResults(20);</b>
 * // run the query
 * List&lt;Person&gt; personList = queries.listPersons();
 * // personList contains rows 11 to 30 of the result set
 * </pre>
 *
 * @see QueryObjectFactory#setSQLDialect(SQLDialect)
 * @see SQLDialect
 */
public interface Paging {

    /**
     * Sets the zero-based index of the first row to return.
     *
     * <p>Paging is disabled if both the first result and the maximum number of
     * rows are 0. The value is reset to 0 after each call to a query method.
     *
     * @param firstResult the zero-based index of the first result row
     * @return this
     */
    Paging setFirstResult(int firstResult);

    /**
     * Sets the maximum number of rows to return.
     *
     * <p>Paging is disabled if both the first result and the maximum number of
     * rows are 0. If only the first result is set, all rows from the first result
     * onwards are returned. The value is reset to 0 after each call to a query method.
     *
     * @param maxResults maximum number of rows, or 0 for no limit
     * @return this
     */
    Paging setMaxResults(int maxResults);
}
