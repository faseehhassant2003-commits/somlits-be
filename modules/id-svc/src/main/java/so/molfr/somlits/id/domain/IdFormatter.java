package so.molfr.somlits.id.domain;

import java.util.Locale;

public class IdFormatter {

    public static String format(IdKind kind, IdScope scope,
                                long sequence, int year) {

        scope.validate(kind);
        if (String.valueOf(sequence).length() > kind.width()) {
            throw new IdException(
                    "SEQUENCE_FULL",
                    "Sequence limit exceeded"
            );
        }
        String seq = String.format(
                Locale.ROOT, "%0" + kind.width() + "d", sequence
        );
        String region = scope.region();

        return switch (kind) {

            case OWNER,KEEPER -> {
                String prefix = kind == IdKind.OWNER ? "SO" : "KP";
                int check = CheckDigit.calculate(region + seq);
                yield prefix+"-"+region+"-"+seq+"-"+check;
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
            case HERD -> "HRD-"+region+"-"+seq;
            case PERMIT ->"MP-"+region+"-"+year+"-"+seq;
            case TRANSFER -> "TR-" +
                    String.format(Locale.ROOT, "%02d", year % 100)
                    + "-" + seq;
            case CONSIGNMENT ->"CNS-"+year+"-"+seq;
            case EXPORT_CERT ->"SO-"+scope.country()+"-"+year+"-"+seq;
            default -> throw new UnsupportedOperationException(
                    "ID format not implemented yet"
            );
        };
    }
    public static boolean isValid(IdKind kind, String value) {

        if (kind == null || value == null || value.isBlank()) {
            return false;
        }

        return switch (kind) {

            case OWNER -> {
                if (!value.matches("SO-\\d{2}-\\d{7}-\\d")) {
                    yield false;
                }

                String[] parts = value.split("-");

                String digits = parts[1] + parts[2] + parts[3];

                yield CheckDigit.isValid(digits);
            }

            default -> false;
        };
    }
}