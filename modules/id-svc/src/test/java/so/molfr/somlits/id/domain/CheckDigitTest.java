package so.molfr.somlits.id.domain;

import org.junit.jupiter.api.Test;
import so.molfr.somlits.common.annotation.Req;

import static org.junit.jupiter.api.Assertions.*;

class CheckDigitTest {

    @Req("FR-UR-11")
    @Test
    void shouldCalculateOwnerCheckDigit() {
        assertEquals(1, CheckDigit.calculate("070000001"));
    }

    @Req("FR-UR-12")
    @Test
    void shouldRejectMalformedDigits() {
        assertThrows(IllegalArgumentException.class, () -> CheckDigit.calculate(null));
        assertThrows(IllegalArgumentException.class, () -> CheckDigit.calculate(""));
        assertThrows(IllegalArgumentException.class, () -> CheckDigit.calculate("123ABC"));
        assertFalse(CheckDigit.isValid("12ABC"));
    }
}
