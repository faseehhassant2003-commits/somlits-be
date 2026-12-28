package so.molfr.somlits.id.domain;

import org.junit.jupiter.api.Test;
import so.molfr.somlits.common.annotation.Req;

import static org.junit.jupiter.api.Assertions.*;
class IdKindTest {
    @Test
    @Req("FR-UR-11")
    void shouldHaveSevenDigitsForOwner() {
        assertEquals(7, IdKind.OWNER.width());
    }

    @Test
    @Req("FR-UR-15")
    void shouldHaveFourDigitsForTablet() {
        assertEquals(4, IdKind.TABLET.width());
    }
    @Test
    @Req("FR-UR-14")
    void shouldHaveNineDigitsForBusiness() {
        assertEquals(9, IdKind.BUSINESS.width());
    }

    @Test
    @Req("FR-UR-19")
    void shouldNotIssueAnimalId() {
        assertFalse(IdKind.ANIMAL.isIssuable());
    }

    @Test
    @Req("FR-UR-17")
    void shouldNotIssueTemporaryId() {
        assertFalse(IdKind.TMP.isIssuable());
    }
    @Test
    @Req("FR-UR-11")
    void shouldAllowOwnerIdIssuance() {
        assertTrue(IdKind.OWNER.isIssuable());
    }
}