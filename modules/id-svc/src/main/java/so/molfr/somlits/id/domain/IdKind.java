package so.molfr.somlits.id.domain;

public enum IdKind {

    OWNER(7),
    KEEPER(7),
    PIN(5),
    BUSINESS(9),
    LICENCE(5),
    TABLET(4),
    IMPORT_AUTHORITY(4),
    HELPDESK(4),
    SOC(4),
    HERD(6),
    PERMIT(6),
    TRANSFER(6),
    CONSIGNMENT(6),
    EXPORT_CERT(6),

    ANIMAL(0),
    TMP(0);

    private final int width;

    IdKind(int width) {
        this.width = width;
    }

    public int width() {
        return width;
    }

    public boolean isIssuable() {
        return width > 0;
    }
}