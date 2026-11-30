package rs.ftn.aplikacija.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record NovcanikDto(
        Long id,
        String naziv,
        BigDecimal pocetnoStanje,
        BigDecimal trenutnoStanje,
        Long valutaId,
        String valuta,
        LocalDate datumKreiranja,
        boolean stedni,
        boolean arhiviran
) {

    public record Zahtev(
            @NotBlank(message = "Naziv novcanika je obavezan") String naziv,
            @PositiveOrZero(message = "Pocetno stanje ne moze biti negativno") BigDecimal pocetnoStanje,
            @NotNull(message = "Valuta je obavezna") Long valutaId,
            boolean stedni
    ) {
    }

    /** Ukupno i pojedinacno stanje (dashboard / statistika). */
    public record Stanje(String valuta, BigDecimal ukupno, BigDecimal ukupnoStedni, List<StavkaStanja> novcanici) {
    }

    public record StavkaStanja(
            Long id,
            String naziv,
            String valuta,
            BigDecimal trenutnoStanje,
            BigDecimal uValutiKorisnika,
            boolean stedni
    ) {
    }
}
