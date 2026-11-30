package rs.ftn.aplikacija.entity.klase.enums;

import java.time.LocalDate;

/** Interval u kom se ponavljajuca transakcija automatski generise. */
public enum Ucestalost {
    DNEVNA,
    NEDELJNA,
    MESECNA,
    KVARTALNA,
    GODISNJA;

    public LocalDate sledeci(LocalDate datum) {
        return switch (this) {
            case DNEVNA -> datum.plusDays(1);
            case NEDELJNA -> datum.plusWeeks(1);
            case MESECNA -> datum.plusMonths(1);
            case KVARTALNA -> datum.plusMonths(3);
            case GODISNJA -> datum.plusYears(1);
        };
    }
}
