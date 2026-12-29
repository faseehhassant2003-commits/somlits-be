package so.molfr.somlits.id.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import so.molfr.somlits.common.annotation.Req;

import static org.junit.jupiter.api.Assertions.*;

class IdFormatterTest {

    @Req("PRD-01-5.1")
    @ParameterizedTest
    @CsvSource({
            "OWNER,            07,   ,   , 1,    SO-07-0000001-1,   SO-07-000001-1",
            "KEEPER,           07,   ,   , 3105, KP-07-0003105-7,   KP-07-0003105-9",
            "PIN,              07, 03,   , 1,    0703000018,         0703000019",
            "BUSINESS,           ,   ,   , 1,    SOB-000000001,      SOB-00001",
            "LICENCE,          07,   ,   , 1,    TRD-07-00001,       TRD-7-00001",
            "TABLET,             ,   ,   , 1,    TAB-0001,           TAB-001",
            "IMPORT_AUTHORITY,   ,   , KE, 1,    IA-0001-KE,         IA-0001-ke",
            "HELPDESK,           ,   ,   , 1,    HDA-0001,           HDA-01",
            "SOC,                ,   ,   , 1,    SOCA-0001,          SOC-0001",
            "HERD,             07,   ,   , 1,    HRD-07-000001,      HRD-7-000001",
            "PERMIT,           07,   ,   , 1,    MP-07-2026-000001,  MP-07-26-000001",
            "TRANSFER,           ,   ,   , 1,    TR-26-000001,       TR-2026-000001",
            "CONSIGNMENT,        ,   ,   , 1,    CNS-2026-000001,    CNS-26-000001",
            "EXPORT_CERT,        ,   , KE, 1,    SO-KE-2026-000001,  SO-ke-2026-000001"
    })
    void shouldFormatAndValidateEachKind(IdKind kind, String region, String district,
                                         String country, long sequence, String expected, String invalid) {
        var scope = new IdScope(region, district, country);
        String value = IdFormatter.format(kind, scope, sequence, 2026);

        assertEquals(expected, value);
        assertTrue(IdFormatter.isValid(kind, value));
        assertFalse(IdFormatter.isValid(kind, invalid));
    }

    @Req("FR-UR-12")
    @Test
    void shouldCheckOwnerExamples() {
        assertTrue(IdFormatter.isValid(IdKind.OWNER, "SO-07-0045128-9"));   // TC-UR-008
        assertFalse(IdFormatter.isValid(IdKind.OWNER, "SO-07-0045218-9"));  // TC-UR-009
        assertFalse(IdFormatter.isValid(IdKind.OWNER, "SO-07-045128-9"));   // TC-UR-010
    }

    @Req("FR-UR-19")
    @Test
    void shouldCheckPinExamples() {
        assertTrue(IdFormatter.isValid(IdKind.PIN, "0703004127"));  // TC-UR-011
        assertFalse(IdFormatter.isValid(IdKind.PIN, "0703004126")); // TC-UR-012
    }

    @Req("FR-UR-19")
    @Test
    void shouldCheckAnimalTag() {
        assertTrue(IdFormatter.isValid(IdKind.ANIMAL, "706123456789012"));
        assertFalse(IdFormatter.isValid(IdKind.ANIMAL, "705123456789012"));
    }

    @Req("FR-UR-17")
    @Test
    void shouldCheckTemporaryId() {
        assertTrue(IdFormatter.isValid(IdKind.TMP, "TMP-DEV01-000001"));
        assertFalse(IdFormatter.isValid(IdKind.TMP, "TMP-DEV01-001"));
    }

    @Req("PRD-01-5.1")
    @Test
    void shouldKeepLeadingZeroInTransferYear() {
        var scope = new IdScope(null, null, null);
        assertEquals("TR-05-000001", IdFormatter.format(IdKind.TRANSFER, scope, 1, 2005));
    }

    @Req("PRD-01-8")
    @Test
    void shouldRequirePositiveSequence() {
        var scope = new IdScope(null, null, null);
        assertThrows(IllegalArgumentException.class, () -> IdFormatter.format(IdKind.TABLET, scope, 0, 2026));
        assertThrows(IllegalArgumentException.class, () -> IdFormatter.format(IdKind.TABLET, scope, -1, 2026));
    }
}
