package rs.ftn.aplikacija.dto;

import rs.ftn.aplikacija.entity.klase.enums.Tip;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Odgovori za statistiku. Svi iznosi su preracunati u zadatu valutu (valuta korisnika ili EUR za admina). */
public final class StatistikaDto {

    private StatistikaDto() {
    }

    /** Prihodi/troskovi grupisani po danu, nedelji, mesecu, kvartalu ili godini. */
    public record Pregled(
            String valuta,
            BigDecimal ukupnoPrihodi,
            BigDecimal ukupnoTroskovi,
            BigDecimal saldo,
            List<PeriodStavka> periodi
    ) {
    }

    public record PeriodStavka(
            String oznaka,
            LocalDate pocetak,
            LocalDate kraj,
            BigDecimal prihodi,
            BigDecimal troskovi,
            BigDecimal razlika
    ) {
    }

    /** Za graficki prikaz po kategorijama. */
    public record PoKategorijama(String valuta, Tip tip, BigDecimal ukupno, List<KategorijaStavka> stavke) {
    }

    public record KategorijaStavka(Long kategorijaId, String naziv, BigDecimal suma, long brojTransakcija,
                                   BigDecimal procenat) {
    }

    public record TopTransakcija(TransakcijaDto transakcija, BigDecimal preracunatIznos, String valuta) {
    }
}
