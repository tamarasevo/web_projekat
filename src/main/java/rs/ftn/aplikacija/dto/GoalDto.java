package rs.ftn.aplikacija.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Cilj stednje sa izracunatim napretkom. */
public record GoalDto(
        Long id,
        String naziv,
        BigDecimal ciljniIznos,
        LocalDate rok,
        LocalDate datumKreiranja,
        Long novcanikId,
        String novcanik,
        String valuta,
        BigDecimal trenutniIznos,
        BigDecimal preostaliIznos,
        BigDecimal procenat,
        long preostaloDana,
        boolean ostvaren,
        boolean istekao,
        /** Koliko treba mesecno uplacivati da bi se cilj ostvario do roka. */
        BigDecimal potrebnoMesecno
) {

    /** Zadaje se ili postojeci stedni novcanik (novcanikId) ili podaci za novi (noviNovcanik). */
    public record Zahtev(
            @NotBlank(message = "Naziv cilja je obavezan") String naziv,
            @NotNull(message = "Ciljni iznos je obavezan") @Positive(message = "Ciljni iznos mora biti veci od 0") BigDecimal ciljniIznos,
            @NotNull(message = "Rok je obavezan") @Future(message = "Rok mora biti u buducnosti") LocalDate rok,
            Long novcanikId,
            @Valid NovcanikDto.Zahtev noviNovcanik
    ) {
    }

    public record IzmenaZahtev(
            @NotBlank(message = "Naziv cilja je obavezan") String naziv,
            @NotNull(message = "Ciljni iznos je obavezan") @Positive(message = "Ciljni iznos mora biti veci od 0") BigDecimal ciljniIznos,
            @NotNull(message = "Rok je obavezan") LocalDate rok
    ) {
    }

    /** Podaci za grafik napretka: stanje stednog novcanika kroz vreme. */
    public record Napredak(GoalDto cilj, List<Tacka> tacke) {
    }

    public record Tacka(LocalDate datum, BigDecimal stanje) {
    }
}
