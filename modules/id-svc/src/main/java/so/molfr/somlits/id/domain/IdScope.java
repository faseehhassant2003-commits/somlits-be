package so.molfr.somlits.id.domain;


public record IdScope(
        String region,
        String district,
        String country
){
    public String counterScope(IdKind kind, int year) {
        return switch (kind) {
            case OWNER, KEEPER, LICENCE, HERD -> region;

            case PIN -> region + district;

            case BUSINESS, TABLET, IMPORT_AUTHORITY,
                 HELPDESK, SOC -> "ALL";

            case PERMIT -> region + "-" + year;

            case TRANSFER, CONSIGNMENT -> String.valueOf(year);

            case EXPORT_CERT -> country + "-" + year;

            case ANIMAL, TMP ->
                    throw new IdException(
                            "NOT_ISSUABLE",
                            "ID cannot be issued"
                    );
        };
    }
    public void validate(IdKind kind) {

        switch (kind) {

            case OWNER, KEEPER, LICENCE, HERD, PERMIT -> {
                if (region == null || !region.matches("[0-9]{2}")) {
                    throw new IdException(
                            "BAD_SCOPE",
                            "Region must contain exactly two digits"
                    );
                }
            }

            case PIN -> {
                if (region == null || !region.matches("[0-9]{2}")) {
                    throw new IdException(
                            "BAD_SCOPE",
                            "Region must contain exactly two digits"
                    );
                }

                if (district == null || !district.matches("[0-9]{2}")) {
                    throw new IdException(
                            "BAD_SCOPE",
                            "District must contain exactly two digits"
                    );
                }
            }

            case IMPORT_AUTHORITY, EXPORT_CERT -> {
                if (country == null || !country.matches("[A-Z]{2}")) {
                    throw new IdException(
                            "BAD_SCOPE",
                            "Country must contain two uppercase letters"
                    );
                }
            }

            case ANIMAL, TMP ->
                    throw new IdException(
                            "NOT_ISSUABLE",
                            "ID cannot be issued"
                    );

            default -> {
                // No geographical scope required
            }
        }
    }

}