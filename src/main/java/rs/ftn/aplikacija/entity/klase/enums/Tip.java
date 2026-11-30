package rs.ftn.aplikacija.entity.klase.enums;

public enum Tip {
    PRIHOD,
    TROSAK,
    /** Prebacivanje sa jednog novcanika na drugi (koristi se samo kod transakcija, ne kod kategorija). */
    TRANSFER
}
