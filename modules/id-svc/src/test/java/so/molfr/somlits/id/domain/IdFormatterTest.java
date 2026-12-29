package so.molfr.somlits.id.domain;

import org.junit.jupiter.api.Test;
import so.molfr.somlits.common.annotation.Req;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IdFormatterTest {

    @Test
    @Req("FR-UR-11")
    void shouldGenerateOwnerId() {

        IdScope scope = new IdScope("07", null, null);

        String result = IdFormatter.format(
                IdKind.OWNER, scope, 1, 2026
        );
        assertEquals("SO-07-0000001-1", result);
    }

    @Test
    @Req("FR-UR-13")
    void shouldGenerateKeeperId() {

        IdScope scope = new IdScope("07", null, null);

        String result = IdFormatter.format(
                IdKind.KEEPER, scope, 3105, 2026
        );
        assertEquals("KP-07-0003105-7", result);
    }

    @Test
    @Req("FR-UR-19")
    void shouldGeneratePremisesId() {

        IdScope scope = new IdScope("07", "03", null);

        String result = IdFormatter.format(
                IdKind.PIN, scope, 1, 2026
        );
        assertEquals("0703000018", result);
    }

    @Test
    @Req("FR-UR-14")
    void shouldGenerateBusinessId() {
        IdScope scope = new IdScope(null, null, null);
        String result = IdFormatter.format(
                IdKind.BUSINESS, scope, 1, 2026
        );
        assertEquals("SOB-000000001", result);
    }

    @Test
    @Req("FR-UR-14")
    void shouldGenerateLicenceId() {

        IdScope scope = new IdScope("07", null, null);

        String result = IdFormatter.format(
                IdKind.LICENCE, scope, 1, 2026
        );
        assertEquals("TRD-07-00001", result);
    }

    @Test
    @Req("FR-UR-15")
    void shouldGenerateTabletId() {
        IdScope scope = new IdScope(null, null, null);
        String result = IdFormatter.format(
                IdKind.TABLET, scope, 1, 2026
        );
        assertEquals("TAB-0001", result);
    }

    @Test
    @Req("FR-UR-16")
    void shouldGenerateImportAuthorityId() {
        IdScope scope = new IdScope(null, null, "KE");

        String result = IdFormatter.format(
                IdKind.IMPORT_AUTHORITY, scope, 1, 2026
        );
        assertEquals("IA-0001-KE", result);
    }

    @Test
    @Req("FR-UR-16")
    void shouldGenerateHelpdeskId() {
        IdScope scope = new IdScope(null, null, null);

        String result = IdFormatter.format(
                IdKind.HELPDESK, scope, 1, 2026
        );
        assertEquals("HDA-0001", result);
    }

    @Test
    @Req("FR-UR-16")
    void shouldGenerateSocId() {
        IdScope scope = new IdScope(null, null, null);

        String result = IdFormatter.format(
                IdKind.SOC, scope, 1, 2026
        );
        assertEquals("SOCA-0001", result);
    }
}
