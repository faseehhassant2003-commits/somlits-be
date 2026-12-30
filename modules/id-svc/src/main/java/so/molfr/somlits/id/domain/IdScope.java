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
            case REGION, REGION_YEAR -> requirePresent(region, "Region");
            case DISTRICT -> {
                requirePresent(region, "Region");
                requirePresent(district, "District");
            }
            case COUNTRY_YEAR -> requirePresent(country, "Country");
            case ALL -> {
                // The country appears in the ID but does not split the national counter.
                if (kind == IdKind.IMPORT_AUTHORITY) {
                    requirePresent(country, "Country");
                }
            }
            case YEAR -> { }
            case NONE -> throw new IdException("NOT_ISSUABLE", "ID cannot be issued");
        }

        // Optional fields must also match the API format when supplied.
        if (region != null) {
            requireTwoDigits(region, "Region");
        }
        if (district != null) {
            requireTwoDigits(district, "District");
        }
        if (country != null) {
            requireCountry();
        }
    }

    private static void requirePresent(String value, String field) {
        if (value == null) {
            throw new IdException("BAD_SCOPE", field + " is required");
        }
    }

    private static void requireTwoDigits(String value, String field) {
        if (!value.matches("[0-9]{2}")) {
            throw new IdException("BAD_SCOPE", field + " must contain exactly two digits");
        }
    }

    private void requireCountry() {
        if (!country.matches("[A-Z]{2}")) {
            throw new IdException("BAD_SCOPE", "Country must contain two uppercase letters");
        }
    }
}
