package so.molfr.somlits.id.domain;

import org.junit.jupiter.api.Test;
import so.molfr.somlits.common.annotation.Req;

import static org.junit.jupiter.api.Assertions.*;

class IdFormatterTest {

    @Test
    @Req("FR-UR-11")
    void shouldGenerateOwnerId() {

        IdScope scope = new IdScope("07", null, null);

        String result = IdFormatter.format(
                IdKind.OWNER, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("SO-07-0000001-1", result);
    }
    @Test
    @Req("FR-UR-13")
    void shouldGenerateKeeperId() {

        IdScope scope = new IdScope("07", null, null);

        String result = IdFormatter.format(
                IdKind.KEEPER, scope, 3105, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("KP-07-0003105-7", result);
    }
    @Test
    @Req("FR-UR-19")
    void shouldGeneratePremisesId() {

        IdScope scope = new IdScope("07", "03", null);

        String result = IdFormatter.format(
                IdKind.PIN, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("0703000018", result);
    }
    @Test
    @Req("FR-UR-14")
    void shouldGenerateBusinessId() {
        IdScope scope = new IdScope(null, null, null);
        String result=IdFormatter.format(
                IdKind.BUSINESS,scope,1,2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("SOB-000000001", result);
    }

    @Test
    @Req("FR-UR-14")
    void shouldGenerateLicenceId() {

        IdScope scope = new IdScope("07",null,null);

        String result = IdFormatter.format(
                IdKind.LICENCE, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("TRD-07-00001", result);
    }

    @Test
    @Req("FR-UR-15")
    void shouldGenerateTabletId() {
        IdScope scope = new IdScope(null, null, null);
        String result = IdFormatter.format(
                IdKind.TABLET, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("TAB-0001", result);
    }

    @Test
    @Req("FR-UR-16")
    void shouldGenerateImportAuthorityId() {
        IdScope scope = new IdScope(null, null, "KE");

        String result = IdFormatter.format(
                IdKind.IMPORT_AUTHORITY, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("IA-0001-KE", result);
    }

    @Test
    @Req("FR-UR-16")
    void shouldGenerateHelpdeskId() {
        IdScope scope = new IdScope(null, null, null);

        String result = IdFormatter.format(
                IdKind.HELPDESK, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("HDA-0001", result);
    }

    @Test
    @Req("FR-UR-16")
    void shouldGenerateSocId() {
        IdScope scope = new IdScope(null, null, null);

        String result = IdFormatter.format(
                IdKind.SOC, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("SOCA-0001", result);
    }
    @Test
    @Req("PRD-01-5.1")
    void shouldGenerateHerdId() {
        IdScope scope = new IdScope("07", null, null);

        String result = IdFormatter.format(
                IdKind.HERD, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("HRD-07-000001", result);
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldGeneratePermitId() {
        IdScope scope = new IdScope("07", null, null);

        String result = IdFormatter.format(
                IdKind.PERMIT, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("MP-07-2026-000001", result);
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldGenerateTransferId() {
        IdScope scope = new IdScope(null, null, null);

        String result = IdFormatter.format(
                IdKind.TRANSFER, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("TR-26-000001", result);
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldGenerateConsignmentId() {
        IdScope scope = new IdScope(null, null, null);

        String result = IdFormatter.format(
                IdKind.CONSIGNMENT, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("CNS-2026-000001", result);
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldGenerateExportCertificateId() {
        IdScope scope = new IdScope(null, null, "KE");
        String result = IdFormatter.format(
                IdKind.EXPORT_CERT, scope, 1, 2026
        );
        System.out.println("Generated ID: " + result);
        assertEquals("SO-KE-2026-000001", result);
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldKeepLeadingZeroInTransferYear() {
        IdScope scope = new IdScope(null, null, null);
        String result = IdFormatter.format(
                IdKind.TRANSFER, scope, 1, 2005
        );
        System.out.println("Generated ID: " + result);
        assertEquals("TR-05-000001", result);
    }
    @Test
    @Req("ID-P1")
    void shouldRejectSequenceOverflow() {

        IdScope scope = new IdScope(null, null, null);

        IdException error = assertThrows(
                IdException.class,
                () -> IdFormatter.format(IdKind.TABLET, scope, 10000, 2026)
        );

        assertEquals("SEQUENCE_FULL", error.getCode());
    }
    @Test
    @Req("FR-UR-12")
    void shouldAcceptValidOwnerId() {
        assertTrue(IdFormatter.isValid(
                IdKind.OWNER, "SO-07-0045128-9"
        ));
    }

    @Test
    @Req("FR-UR-12")
    void shouldRejectIncorrectOwnerCheckDigit() {
        assertFalse(IdFormatter.isValid(
                IdKind.OWNER, "SO-07-0045218-9"
        ));
    }

    @Test
    @Req("FR-UR-12")
    void shouldRejectShortOwnerId() {
        assertFalse(IdFormatter.isValid(
                IdKind.OWNER, "SO-07-045128-9"
        ));
    }
    @Test
    @Req("FR-UR-13")
    void shouldAcceptValidKeeperId() {
        assertTrue(IdFormatter.isValid(
                IdKind.KEEPER, "KP-07-0003105-7"
        ));
    }
    @Test
    @Req("FR-UR-12")
    void shouldRejectInvalidKeeperId() {
        assertFalse(IdFormatter.isValid(
                IdKind.KEEPER, "KP-07-0003105-9"
        ));
    }
    @Test
    @Req("FR-UR-19")
    void shouldAcceptValidPin() {
        assertTrue(IdFormatter.isValid(
                IdKind.PIN, "0703004127"
        ));
    }
    @Test
    @Req("FR-UR-19")
    void shouldRejectInvalidPin() {
        assertFalse(IdFormatter.isValid(
                IdKind.PIN, "0703004126"
        ));
    }
    @Test
    @Req("FR-UR-14")
    void shouldAcceptValidBusinessId() {
        assertTrue(IdFormatter.isValid(
                IdKind.BUSINESS, "SOB-000000001"
        ));
    }   @Test
    @Req("FR-UR-14")
    void shouldRejectInvalidBusinessId() {
        assertFalse(IdFormatter.isValid(
                IdKind.BUSINESS, "SOB-00001"
        ));
    }
    @Test
    @Req("FR-UR-14")
    void shouldAcceptValidLicenceId() {
        assertTrue(IdFormatter.isValid(
                IdKind.LICENCE, "TRD-07-00001"
        ));
    }
    @Test
    @Req("FR-UR-14")
    void shouldRejectInvalidLicenceId() {
        assertFalse(IdFormatter.isValid(
                IdKind.LICENCE, "TRD-7-00001"
        ));
    }
    @Test
    @Req("FR-UR-15")
    void shouldAcceptValidTabletId() {
        assertTrue(IdFormatter.isValid(IdKind.TABLET, "TAB-0001"));
    }

    @Test
    @Req("FR-UR-15")
    void shouldRejectInvalidTabletId() {
        assertFalse(IdFormatter.isValid(IdKind.TABLET, "TAB-001"));
    }

    @Test
    @Req("FR-UR-16")
    void shouldAcceptValidImportAuthorityId() {
        assertTrue(IdFormatter.isValid(
                IdKind.IMPORT_AUTHORITY, "IA-0001-KE"));
    }

    @Test
    @Req("FR-UR-16")
    void shouldRejectInvalidImportAuthorityId() {
        assertFalse(IdFormatter.isValid(
                IdKind.IMPORT_AUTHORITY, "IA-0001-ke"));
    }

    @Test
    @Req("FR-UR-16")
    void shouldAcceptValidHelpdeskId() {
        assertTrue(IdFormatter.isValid(IdKind.HELPDESK, "HDA-0001"));
    }

    @Test
    @Req("FR-UR-16")
    void shouldRejectInvalidHelpdeskId() {
        assertFalse(IdFormatter.isValid(IdKind.HELPDESK, "HDA-01"));
    }
    @Test
    @Req("FR-UR-16")
    void shouldAcceptValidSocId() {
        assertTrue(IdFormatter.isValid(IdKind.SOC, "SOCA-0001"));
    }
    @Test
    @Req("FR-UR-16")
    void shouldRejectInvalidSocId() {
        assertFalse(IdFormatter.isValid(IdKind.SOC, "SOC-0001"));
    }
    @Test
    @Req("PRD-01-5.1")
    void shouldAcceptValidHerdId() {
        assertTrue(IdFormatter.isValid(IdKind.HERD, "HRD-07-000001"));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldRejectInvalidHerdId() {
        assertFalse(IdFormatter.isValid(IdKind.HERD, "HRD-7-000001"));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldAcceptValidPermitId() {
        assertTrue(IdFormatter.isValid(IdKind.PERMIT, "MP-07-2026-000001"));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldRejectInvalidPermitId() {
        assertFalse(IdFormatter.isValid(IdKind.PERMIT, "MP-07-26-000001"));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldAcceptValidTransferId() {
        assertTrue(IdFormatter.isValid(IdKind.TRANSFER, "TR-26-000001"));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldRejectInvalidTransferId() {
        assertFalse(IdFormatter.isValid(IdKind.TRANSFER, "TR-2026-000001"));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldAcceptValidConsignmentId() {
        assertTrue(IdFormatter.isValid(IdKind.CONSIGNMENT, "CNS-2026-000001"));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldRejectInvalidConsignmentId() {
        assertFalse(IdFormatter.isValid(IdKind.CONSIGNMENT, "CNS-26-000001"));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldAcceptValidExportCertificateId() {
        assertTrue(IdFormatter.isValid(IdKind.EXPORT_CERT, "SO-KE-2026-000001"));
    }

    @Test
    @Req("PRD-01-5.1")
    void shouldRejectInvalidExportCertificateId() {
        assertFalse(IdFormatter.isValid(IdKind.EXPORT_CERT, "SO-ke-2026-000001"));
    }
    @Test
    @Req("FR-UR-19")
    void shouldAcceptValidAnimalId() {
        assertTrue(IdFormatter.isValid(
                IdKind.ANIMAL, "706123456789012"));
    }
    @Test
    @Req("FR-UR-19")
    void shouldRejectInvalidAnimalId() {
        assertFalse(IdFormatter.isValid(
                IdKind.ANIMAL, "705123456789012"));
    }
    @Test
    @Req("FR-UR-17")
    void shouldAcceptValidTemporaryId() {
        assertTrue(IdFormatter.isValid(
                IdKind.TMP, "TMP-DEV01-000001"));
    }
    @Test
    @Req("FR-UR-17")
    void shouldRejectInvalidTemporaryId() {
        assertFalse(IdFormatter.isValid(
                IdKind.TMP, "TMP-DEV01-001"));
    }

    @Test
    @Req("PRD-01-8")
    void shouldRejectZeroSequence() {
        IdScope scope = new IdScope(null, null, null);

        assertThrows(IllegalArgumentException.class,
                () -> IdFormatter.format(IdKind.TABLET, scope, 0, 2026));
    }

    @Test
    @Req("PRD-01-8")
    void shouldRejectNegativeSequence() {
        IdScope scope = new IdScope(null, null, null);

        assertThrows(IllegalArgumentException.class,
                () -> IdFormatter.format(IdKind.TABLET, scope, -1, 2026));
    }
}