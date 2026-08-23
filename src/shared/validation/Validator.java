package shared.validation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * Checks that a single value has the right shape.
 * Every check returns false for null rather than throwing, so a bad value in a
 * data file is reported as invalid instead of crashing the caller.
 */
public class Validator {
    private Validator() {
        throw new AssertionError("no instances");
    }

    private static final String EMAIL_REGEX = "^[\\w.+-]+@[\\w-]+\\.[a-zA-Z]{2,}$";
    private static final String PHONE_REGEX = "^[0-9]{7,15}$";

    /**
     * Checks that a value looks like an email address.
     * @param email The value to check.
     * @return true if it matches name@domain.tld.
     */
    public static boolean isValidEmail (String email){
        return email != null && email.matches(EMAIL_REGEX);

    }

    /**
     * Checks whether a value is missing or blank.
     * @param value The value to check.
     * @return true if it is null, empty, or only spaces.
     */
    public static boolean isEmpty (String value){
        return value == null || value.trim().isEmpty();
    }

    /**
     * Checks that a value is a phone number.
     * @param phone The value to check.
     * @return true if it is 7 to 15 digits with nothing else.
     */
    public static boolean isValidPhone(String phone) {
        return phone != null && phone.matches(PHONE_REGEX);
    }

    /**
     * Checks that a value can be read as a number.
     * @param value The value to check.
     * @return true if it parses as a finite double.
     */
    public static boolean isValidNumber(String value) {
        if (value == null) {
            return false;
        }
        try {
            // "NaN" and "Infinity" parse happily but are not a usable fee, bed
            // count or coverage amount - and NaN is not even equal to itself,
            // so it silently defeats every "has this changed?" check downstream.
            return Double.isFinite(Double.parseDouble(value));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Checks that a value is a number that is not negative.
     * @param value The value to check.
     * @return true if it is a finite number of zero or more.
     */
    public static boolean isValidPositiveNumber(String value) {
        return isValidNumber(value) && Double.parseDouble(value) >= 0;
    }

    /**
     * Checks that a value is a date.
     * @param date The value to check.
     * @return true if it parses as a LocalDate, for example 2026-08-02.
     */
    public static boolean isValidDate(String date) {
        if (date == null) {
            return false;
        }
        try {
            LocalDate.parse(date);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    /**
     * Checks that a value is a boolean.
     * @param value The value to check.
     * @return true if it is "true" or "false", ignoring case.
     */
    public static boolean isValidBoolean(String value) {
        return "true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value);
    }

    /**
     * Checks that a value is a date and time.
     * @param value The value to check.
     * @return true if it parses as a LocalDateTime, for example 2026-08-02T18:31:04.
     */
    public static boolean isValidTimestamp(String value) {
        if (value == null) {
            return false;
        }
        try {
            LocalDateTime.parse(value);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
}
