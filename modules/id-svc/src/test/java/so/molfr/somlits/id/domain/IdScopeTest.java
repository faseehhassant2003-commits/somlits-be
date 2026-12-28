package so.molfr.somlits.id.domain;

import org.junit.jupiter.api.Test;
import so.molfr.somlits.common.annotation.Req;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IdScopeTest {

    @Test
    @Req("FR-UR-11")
    void shouldUseRegionForOwner() {

        IdScope scope = new IdScope("07", null, null);

        assertEquals("07", scope.counterScope(IdKind.OWNER, 2026));
    }
    @Test
    @Req("FR-UR-19")
    void shouldUseRegionAndDistrictForPin() {

        IdScope scope = new IdScope("07", "03", null);

        assertEquals("0703", scope.counterScope(IdKind.PIN, 2026));
    }

    @Test
    @Req("FR-UR-14")
    void shouldUseGlobalCounterForBusiness() {

        IdScope scope = new IdScope(null, null, null);

        assertEquals("ALL", scope.counterScope(IdKind.BUSINESS, 2026));
    }

    @Test
    @Req("FR-UR-16")
    void shouldUseGlobalCounterForImportAuthority() {

        IdScope scope = new IdScope(null, null, "KE");

        assertEquals("ALL", scope.counterScope(IdKind.IMPORT_AUTHORITY, 2026));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldUseRegionAndYearForPermit() {

        IdScope scope = new IdScope("07", null, null);

        assertEquals("07-2026",
                scope.counterScope(IdKind.PERMIT, 2026));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldUseYearForTransfer() {

        IdScope scope = new IdScope(null, null, null);

        assertEquals("2026",
                scope.counterScope(IdKind.TRANSFER, 2026));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldUseYearForConsignment() {

        IdScope scope = new IdScope(null, null, null);

        assertEquals("2026",
                scope.counterScope(IdKind.CONSIGNMENT, 2026));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldUseCountryAndYearForExportCertificate() {

        IdScope scope = new IdScope(null, null, "KE");

        assertEquals("KE-2026",
                  scope.counterScope(IdKind.EXPORT_CERT, 2026));
    }
    @Test
    @Req("FR-UR-11")
    void shouldRejectInvalidRegion() {

         IdScope scope = new IdScope("7", null, null);
        IdException error = assertThrows(
                IdException.class,
                () -> scope.validate(IdKind.OWNER)
        );

        assertEquals("BAD_SCOPE", error.getCode());
    }

    @Test
    @Req("FR-UR-19")
    void shouldRejectMissingDistrict() {

        IdScope scope = new IdScope("07", null, null);
        IdException error = assertThrows(
                IdException.class,
                () -> scope.validate(IdKind.PIN)
        );

        assertEquals("BAD_SCOPE", error.getCode());
    }

    @Test
    @Req("FR-UR-16")
    void shouldRejectInvalidCountry() {

        IdScope scope = new IdScope(null, null, "ke");

        IdException error = assertThrows(
                IdException.class,
                () -> scope.validate(IdKind.IMPORT_AUTHORITY)
        );

        assertEquals("BAD_SCOPE", error.getCode());
    }
    @Test
    @Req("FR-UR-19")
    void shouldRejectAnimalIssuance() {

        IdScope scope = new IdScope(null, null, null);

        IdException error = assertThrows(
                IdException.class,
                () -> scope.validate(IdKind.ANIMAL)
        );

        assertEquals("NOT_ISSUABLE", error.getCode());
    }

    @Test
    @Req("FR-UR-17")
    void shouldRejectTemporaryIdIssuance() {

        IdScope scope = new IdScope(null, null, null);

        IdException error = assertThrows(
                IdException.class,
                () -> scope.validate(IdKind.TMP)
        );

        assertEquals("NOT_ISSUABLE", error.getCode());
    }
}