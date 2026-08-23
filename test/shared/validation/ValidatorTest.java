package shared.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Validator holds no state and touches no file, so it is checked directly
 * rather than through a service the way the functional tests are.
 */
class ValidatorTest {

    @Test
    void isValidNumberAcceptsOrdinaryNumbers() {
        assertTrue(Validator.isValidNumber("0"));
        assertTrue(Validator.isValidNumber("150"));
        assertTrue(Validator.isValidNumber("99.50"));
        assertTrue(Validator.isValidNumber("-25"));
    }

    @Test
    void isValidNumberRejectsNaNAndInfinity() {
        // Double.parseDouble accepts all three. A consultation rate of NaN
        // round-trips through the data file as valid and then breaks every
        // "has this changed?" comparison, because NaN != NaN.
        assertFalse(Validator.isValidNumber("NaN"));
        assertFalse(Validator.isValidNumber("Infinity"));
        assertFalse(Validator.isValidNumber("-Infinity"));
    }

    @Test
    void isValidNumberRejectsWhatIsNotANumber() {
        assertFalse(Validator.isValidNumber(null));
        assertFalse(Validator.isValidNumber(""));
        assertFalse(Validator.isValidNumber("abc"));
    }

    @Test
    void isValidPositiveNumberRejectsNegativeAmounts() {
        assertTrue(Validator.isValidPositiveNumber("0"));
        assertTrue(Validator.isValidPositiveNumber("150.75"));
        assertFalse(Validator.isValidPositiveNumber("-1"));
        assertFalse(Validator.isValidPositiveNumber("-0.01"));
        assertFalse(Validator.isValidPositiveNumber("NaN"));
    }
}
