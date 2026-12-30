package so.molfr.somlits.id.domain;

import java.util.regex.Pattern;

public enum IdKind {
    OWNER("SO-\\d{2}-\\d{7}-\\d", 7, Counter.REGION, true),
    KEEPER("KP-\\d{2}-\\d{7}-\\d", 7, Counter.REGION, true),
    PIN("\\d{10}", 5, Counter.DISTRICT, true),
    BUSINESS("SOB-\\d{9}", 9, Counter.ALL, false),
    LICENCE("TRD-\\d{2}-\\d{5}", 5, Counter.REGION, false),
    TABLET("TAB-\\d{4}", 4, Counter.ALL, false),
    IMPORT_AUTHORITY("IA-\\d{4}-[A-Z]{2}", 4, Counter.ALL, false),
    HELPDESK("HDA-\\d{4}", 4, Counter.ALL, false),
    SOC("SOCA-\\d{4}", 4, Counter.ALL, false),
    HERD("HRD-\\d{2}-\\d{6}", 6, Counter.REGION, false),
    PERMIT("MP-\\d{2}-\\d{4}-\\d{6}", 6, Counter.REGION_YEAR, false),
    TRANSFER("TR-\\d{2}-\\d{6}", 6, Counter.YEAR, false),
    CONSIGNMENT("CNS-\\d{4}-\\d{6}", 6, Counter.YEAR, false),
    EXPORT_CERT("SO-[A-Z]{2}-\\d{4}-\\d{6}", 6, Counter.COUNTRY_YEAR, false),
    ANIMAL("706\\d{12}", 0, Counter.NONE, false),
    TMP("TMP-[A-Za-z0-9]+-\\d{6}", 0, Counter.NONE, false);

    public enum Counter {
        ALL, REGION, DISTRICT, REGION_YEAR, YEAR, COUNTRY_YEAR, NONE
    }

    private final Pattern pattern;
    private final int width;
    private final Counter counter;
    private final boolean checkDigit;

    IdKind(String regex, int width, Counter counter, boolean checkDigit) {
        this.pattern = Pattern.compile(regex);
        this.width = width;
        this.counter = counter;
        this.checkDigit = checkDigit;
    }

    public int width() {
        return width;
    }

    public Counter counter() {
        return counter;
    }

    public boolean requiresCheckDigit() {
        return checkDigit;
    }

    public boolean matchesFormat(String value) {
        return value != null && pattern.matcher(value).matches();
    }

    public boolean isIssuable() {
        return counter != Counter.NONE;
    }

    public long maxSequence() {
        long max = 0;
        for (int i = 0; i < width; i++) {
            max = max * 10 + 9;
        }
        return max;
    }
}
