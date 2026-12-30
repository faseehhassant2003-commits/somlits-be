package so.molfr.somlits.id.domain;

import java.util.Locale;

public class IdFormatter {

    public static String format(IdKind kind, IdScope scope, long sequence, int year) {
        scope.validate(kind);
        if (sequence <= 0) {
            throw new IllegalArgumentException("Sequence must be greater than zero");
        }
        if (sequence > kind.maxSequence()) {
            throw new IdException("SEQUENCE_FULL", "Sequence limit exceeded");
        }

        String seq = String.format(Locale.ROOT, "%0" + kind.width() + "d", sequence);
        String region = scope.region();
        String body = switch (kind) {
            case OWNER -> "SO-" + region + "-" + seq;
            case KEEPER -> "KP-" + region + "-" + seq;
            case PIN -> region + scope.district() + seq;
            case BUSINESS -> "SOB-" + seq;
            case LICENCE -> "TRD-" + region + "-" + seq;
            case TABLET -> "TAB-" + seq;
            case IMPORT_AUTHORITY -> "IA-" + seq + "-" + scope.country();
            case HELPDESK -> "HDA-" + seq;
            case SOC -> "SOCA-" + seq;
            case HERD -> "HRD-" + region + "-" + seq;
            case PERMIT -> "MP-" + region + "-" + year + "-" + seq;
            case TRANSFER -> "TR-" + String.format(Locale.ROOT, "%02d", year % 100) + "-" + seq;
            case CONSIGNMENT -> "CNS-" + year + "-" + seq;
            case EXPORT_CERT -> "SO-" + scope.country() + "-" + year + "-" + seq;
            case ANIMAL, TMP -> throw new IdException("NOT_ISSUABLE", "ID cannot be issued");
        };

        if (!kind.requiresCheckDigit()) {
            return body;
        }
        String separator = kind == IdKind.PIN ? "" : "-";
        return body + separator + CheckDigit.calculate(digits(body));
    }

    public static boolean isValid(IdKind kind, String value) {
        if (kind == null || !kind.matchesFormat(value)) {
            return false;
        }
        return !kind.requiresCheckDigit() || CheckDigit.isValid(digits(value));
    }

    private static String digits(String value) {
        return value.replaceAll("[^0-9]", "");
    }
}
