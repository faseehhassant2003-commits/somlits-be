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
}