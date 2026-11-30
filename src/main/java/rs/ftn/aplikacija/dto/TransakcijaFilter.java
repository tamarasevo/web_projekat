package rs.ftn.aplikacija.dto;

import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import rs.ftn.aplikacija.entity.klase.enums.Period;
import rs.ftn.aplikacija.entity.klase.enums.Tip;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Filteri za listu transakcija i statistiku - popunjavaju se iz query parametara, npr.
 * /api/transakcije?kategorijaId=3&datumOd=2025-01-01&datumDo=2025-01-31&minIznos=100
 * ili /api/transakcije?period=MESEC&datum=2025-03-15 (ceo mart 2025).
 */
@Getter
@Setter
public class TransakcijaFilter {
    private Long korisnikId;
    private Long novcanikId;
    private Long kategorijaId;
    /** Deo naziva kategorije (korisno adminu jer svaki korisnik ima svoje kategorije). */
    private String kategorijaNaziv;
    private Tip tip;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate datumOd;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate datumDo;

    private BigDecimal minIznos;
    private BigDecimal maxIznos;
    private Boolean ponavljajuca;
    /** Pretraga po nazivu transakcije. */
    private String pretraga;

    /** Pregled po danu/nedelji/mesecu/kvartalu/godini koji sadrzi zadati datum (podrazumevano danas). */
    private Period period;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate datum;

    /** Ako je zadat period, on odredjuje datumOd i datumDo. */
    public void primeniPeriod() {
        if (period != null) {
            LocalDate d = datum != null ? datum : LocalDate.now();
            datumOd = period.pocetak(d);
            datumDo = period.kraj(d);
        }
    }
}
