package so.molfr.somlits.id.domain;

import java.util.Locale;

public class IdFormatter {

    public static String format(IdKind kind, IdScope scope,
                                long sequence, int year) {

        scope.validate(kind);
        String seq = String.format(
                Locale.ROOT, "%0" + kind.width() + "d", sequence
        );
        String region = scope.region();

        return switch (kind) {

            case OWNER -> {
                int check = CheckDigit.calculate(region + seq);
                yield "SO-" + region + "-" + seq + "-" + check;
            }

            default -> throw new UnsupportedOperationException(
                    "ID format not implemented yet"
            );
        };
    }
}