package uk.co.brunella.qof.dialect;

/**
 * Default SQL dialect used when no dialect is set.
 * <p>
 * This dialect does not support paging: all methods throw a {@code RuntimeException}.
 */
public class DefaultDialect implements SQLDialect {

    public String getLimitString(String sql, boolean hasOffset) {
        throw new RuntimeException("Not supported");
    }

    public boolean limitParametersBeforeQueryParameters() {
        throw new RuntimeException("Not supported");
    }

    public boolean limitAddOffset() {
        throw new RuntimeException("Not supported");
    }

    public boolean limitOffsetFirst() {
        throw new RuntimeException("Not supported");
    }

}
