package rs.ftn.aplikacija.entity.klase.enums;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;

/** Vremenski period za preglede transakcija i statistiku. */
public enum Period {
    DAN,
    NEDELJA,
    MESEC,
    KVARTAL,
    GODINA;

    public LocalDate pocetak(LocalDate d) {
        return switch (this) {
            case DAN -> d;
            case NEDELJA -> d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MESEC -> d.withDayOfMonth(1);
            case KVARTAL -> LocalDate.of(d.getYear(), ((d.getMonthValue() - 1) / 3) * 3 + 1, 1);
            case GODINA -> d.withDayOfYear(1);
        };
    }

    public LocalDate kraj(LocalDate d) {
        LocalDate p = pocetak(d);
        return switch (this) {
            case DAN -> p;
            case NEDELJA -> p.plusDays(6);
            case MESEC -> p.plusMonths(1).minusDays(1);
            case KVARTAL -> p.plusMonths(3).minusDays(1);
            case GODINA -> p.plusYears(1).minusDays(1);
        };
    }

    public String oznaka(LocalDate d) {
        LocalDate p = pocetak(d);
        return switch (this) {
            case DAN -> p.toString();
            case NEDELJA -> String.format("%d-N%02d",
                    p.get(IsoFields.WEEK_BASED_YEAR), p.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
            case MESEC -> String.format("%d-%02d", p.getYear(), p.getMonthValue());
            case KVARTAL -> p.getYear() + "-Q" + ((p.getMonthValue() - 1) / 3 + 1);
            case GODINA -> String.valueOf(p.getYear());
        };
    }
}
