package so.molfr.somlits.id.domain;

import org.junit.jupiter.api.Test;
import so.molfr.somlits.common.annotation.Req;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.*;

class IdKindTest {
    @Req("PRD-01-7.2")
    @Test
    void verifiesAllKinds() {
        var checked = EnumSet.of(IdKind.OWNER, IdKind.KEEPER, IdKind.PIN);
        var external = EnumSet.of(IdKind.ANIMAL, IdKind.TMP);
        for (IdKind kind : IdKind.values()) {
            assertEquals(checked.contains(kind), kind.requiresCheckDigit(), kind.name());
            assertEquals(!external.contains(kind), kind.isIssuable(), kind.name());
            assertEquals(kind.width() > 0, kind.isIssuable(), kind.name());
        }
        assertEquals(9999L, IdKind.TABLET.maxSequence());
        assertEquals(9999999L, IdKind.OWNER.maxSequence());
    }

    @Req("PRD-01-5.1")
    @Test
    void importAuthoritiesShareOneCounterAcrossCountries() {
        IdKind kind = IdKind.IMPORT_AUTHORITY;
        assertEquals(IdKind.Counter.ALL, kind.counter());
        for (String country : new String[]{"KE", "IN"}) {
            IdScope scope = new IdScope(null, null, country);
            scope.validate(kind);
            assertEquals("ALL", scope.counterScope(kind, 2026));
            assertEquals("IA-0001-" + country, IdFormatter.format(kind, scope, 1, 2026));
        }
        assertThrows(IdException.class, () -> new IdScope(null, null, null).validate(kind));
    }
}
