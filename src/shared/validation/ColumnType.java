package shared.validation;

/**
 * The ready-made column rules a model can use in its COLUMNS array.
 * Each constant delegates to the matching check in {@link Validator}.
 */
public enum ColumnType implements ColumnValidator {

    /** Any value that is not blank. */
    TEXT {
        public boolean isValid (String value){ return !Validator.isEmpty(value);}
    },
    /** 7 to 15 digits. */
    PHONE {
        public boolean isValid(String phone) { return Validator.isValidPhone(phone);}
    },
    /** Anything that parses as a finite number. */
    NUMBER {
        public boolean isValid(String number) { return Validator.isValidNumber(number);}
    },
    /** An email address. */
    EMAIL {
        public boolean isValid(String email) { return Validator.isValidEmail(email);}
    },
    /** A date such as 2026-08-02. */
    DATE {
        public boolean isValid(String date) { return Validator.isValidDate(date);}
    },
    /** A time such as 09:30. */
    TIME {
        public boolean isValid(String time) { return Validator.isValidTime(time);}
    },
    /** "true" or "false". */
    BOOLEAN {
        public boolean isValid(String value) { return Validator.isValidBoolean(value);}
    },
    /** A date and time such as 2026-08-02T18:31:04. */
    TIMESTAMP {
        public boolean isValid (String value) { return Validator.isValidTimestamp(value);}
    },
    /** Any value, including empty — for a column with no format constraint, such as a delimited list. */
    ANY {
        public boolean isValid (String value) { return value != null;}
    };
}
