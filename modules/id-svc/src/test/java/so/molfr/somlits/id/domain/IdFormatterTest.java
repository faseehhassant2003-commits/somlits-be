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
}