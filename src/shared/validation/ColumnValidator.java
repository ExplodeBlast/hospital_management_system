package shared.validation;

/**
 * A rule for one column of a data file.
 * Implemented by the {@link ColumnType} constants and by the lambda that
 * {@link #oneOf} returns, so the validation loop can check any column the same
 * way without knowing which kind of rule it is.
 */
public interface ColumnValidator{

    /**
     * Checks one cell against this rule.
     * @param value The cell value to check.
     * @return true if the value is allowed in this column.
     */
    public abstract boolean isValid (String value);

    /**
     * Builds a rule that only allows a fixed set of values.
     * @param validValues The values that are allowed, such as "M" and "F".
     * @return A validator accepting only those values.
     */
    public static ColumnValidator oneOf (String... validValues) {
        return value -> {
            for (String validValue : validValues) {
                if (validValue.equals(value)) return true;
            }
            return false;
        };
    }
}
