package so.molfr.somlits.id.domain;

public record IdScope(String region, String district, String country) {

    public String counterScope(IdKind kind, int year) {
        return switch (kind.counter()) {
            case REGION -> region;
            case DISTRICT -> region + district;
            case ALL -> "ALL";
            case REGION_YEAR -> region + "-" + year;
            case YEAR -> String.valueOf(year);
            case COUNTRY_YEAR -> country + "-" + year;
            case NONE -> throw new IdException("NOT_ISSUABLE", "ID cannot be issued");
        };
    }

    public void validate(IdKind kind) {
        switch (kind.counter()) {
            case REGION, REGION_YEAR -> requireTwoDigits(region, "Region");
            case DISTRICT -> {
                requireTwoDigits(region, "Region");
                requireTwoDigits(district, "District");
            }
            case COUNTRY_YEAR -> requireCountry();
            case ALL -> {
                // The country appears in the ID but does not split the national counter.
                if (kind == IdKind.IMPORT_AUTHORITY) {
                    requireCountry();
                }
            }
            case YEAR -> { }
            case NONE -> throw new IdException("NOT_ISSUABLE", "ID cannot be issued");
        }
    }

    private static void requireTwoDigits(String value, String field) {
        if (value == null || !value.matches("[0-9]{2}")) {
            throw new IdException("BAD_SCOPE", field + " must contain exactly two digits");
        }
    }

    private void requireCountry() {
        if (country == null || !country.matches("[A-Z]{2}")) {
            throw new IdException("BAD_SCOPE", "Country must contain two uppercase letters");
        }
    }
}
