package so.molfr.somlits.id.domain;

import org.junit.jupiter.api.Test;
import so.molfr.somlits.common.annotation.Req;

import static org.junit.jupiter.api.Assertions.*;

public class CheckDigitTest {
    @Test
    @Req("FR-UR-12")
    void shouldAcceptCorrectCheckDigit() {
        assertTrue(CheckDigit.isValid("0700451289"));
    }
    @Test
    @Req("FR-UR-12")
    void shouldRejectIncorrectCheckDigit() {
        assertFalse(CheckDigit.isValid("0700452189"));
    }
    @Test
    @Req("FR-UR-11")
    void shouldCalculateOwnerCheckDigit() {
        assertEquals(1, CheckDigit.calculate("070000001"));
    }
    @Test
    @Req("FR-UR-13")
    void shouldCalculateKeeperCheckDigit() {
        assertEquals(7, CheckDigit.calculate("070003105"));
    }

    @Test
    @Req("FR-UR-19")
    void shouldCalculatePremisesCheckDigit() {
        assertEquals(8, CheckDigit.calculate("070300001"));
    }

    @Test
    @Req("FR-UR-19")
    void shouldRejectIncorrectPremisesCheckDigit() {
        assertFalse(CheckDigit.isValid("0703004126"));
    }

    @Test
    @Req("FR-UR-11")
    void shouldRejectNullInput() {
        assertThrows(IllegalArgumentException.class,
                () -> CheckDigit.calculate(null));
    }

    @Test
    @Req("FR-UR-11")
    void shouldRejectEmptyInput() {
        assertThrows(IllegalArgumentException.class,
                () -> CheckDigit.calculate(""));
    }

    @Test
    @Req("FR-UR-11")
    void shouldRejectNonNumericInput() {
        assertThrows(IllegalArgumentException.class,
                () -> CheckDigit.calculate("123ABC"));
    }

    @Test
    @Req("FR-UR-12")
    void shouldRejectMalformedInput() {
        assertFalse(CheckDigit.isValid("12ABC"));
    }

}