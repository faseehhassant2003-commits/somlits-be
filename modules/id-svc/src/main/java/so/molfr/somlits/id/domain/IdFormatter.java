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

            case OWNER, KEEPER -> {
                String prefix = kind == IdKind.OWNER ? "SO" : "KP";
                int check = CheckDigit.calculate(region + seq);
                yield prefix + "-" + region + "-" + seq + "-" + check;
            }

            case PIN -> {
                String digits = region + scope.district() + seq;
                int check = CheckDigit.calculate(digits);
                yield digits + check;
            }

            case BUSINESS -> "SOB-" + seq;

            case LICENCE -> "TRD-" + region + "-" + seq;

            case TABLET -> "TAB-" + seq;

            case IMPORT_AUTHORITY -> "IA-" + seq + "-" + scope.country();

            case HELPDESK -> "HDA-" + seq;

            case SOC -> "SOCA-" + seq;

            default -> throw new UnsupportedOperationException(
                    "ID format not implemented yet"
            );
        };
    }
}
