package so.molfr.somlits.id.domain;

import java.util.Locale;

public class IdFormatter {

    public static String format(IdKind kind, IdScope scope,
                                long sequence, int year) {

        scope.validate(kind);
        if (sequence <= 0) {
            throw new IllegalArgumentException(
                    "Sequence must be greater than zero"
            );
        }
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

            case OWNER, KEEPER -> {

                String prefix = kind == IdKind.OWNER ? "SO" : "KP";
                if (!value.matches(prefix + "-\\d{2}-\\d{7}-\\d")) {
                    yield false;
                }

                String[] parts = value.split("-");
                String digits = parts[1] + parts[2] + parts[3];
                yield CheckDigit.isValid(digits);
            }
            case PIN -> value.matches("\\d{10}")
                    && CheckDigit.isValid(value);
            case BUSINESS -> value.matches("SOB-\\d{9}");
            case LICENCE -> value.matches("TRD-\\d{2}-\\d{5}");
            case TABLET -> value.matches("TAB-\\d{4}");
            case IMPORT_AUTHORITY -> value.matches("IA-\\d{4}-[A-Z]{2}");
            case HELPDESK -> value.matches("HDA-\\d{4}");
            case SOC -> value.matches("SOCA-\\d{4}");
            case HERD -> value.matches("HRD-\\d{2}-\\d{6}");
            case PERMIT -> value.matches("MP-\\d{2}-\\d{4}-\\d{6}");
            case TRANSFER -> value.matches("TR-\\d{2}-\\d{6}");
            case CONSIGNMENT -> value.matches("CNS-\\d{4}-\\d{6}");
            case EXPORT_CERT -> value.matches("SO-[A-Z]{2}-\\d{4}-\\d{6}");
            case ANIMAL -> value.matches("706\\d{12}");
            case TMP -> value.matches("TMP-[A-Za-z0-9]+-\\d{6}");
        };

    }
}
