package uk.co.brunella.qof.session;

/**
 * Defines the transaction management type.
 *
 * @since 1.1.0
 */
public enum TransactionManagementType {

    /**
     * No explicit transaction management type; the session context's default
     * is used. For a session context with a plain data source, the transaction
     * is committed or rolled back on the JDBC connection. For a JNDI session
     * context, the type configured for the data source is used.
     */
    NONE,

    /**
     * The application (bean) manages the transaction; commit and rollback are
     * performed on the JDBC connection.
     */
    BEAN,

    /**
     * The container manages the transaction; commit and rollback on the
     * user transaction do not affect the JDBC connection.
     */
    CONTAINER
}
