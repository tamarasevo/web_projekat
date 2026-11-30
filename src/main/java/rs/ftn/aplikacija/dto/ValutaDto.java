package rs.ftn.aplikacija.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** vrednost = koliko jedinica valute vredi 1 EUR. */
public record ValutaDto(Long id, String naziv, BigDecimal vrednost) {

    public record Zahtev(
            @NotBlank(message = "Naziv valute je obavezan")
            @Size(max = 10, message = "Naziv valute moze imati najvise 10 karaktera") String naziv,
            @NotNull(message = "Vrednost je obavezna")
            @Positive(message = "Vrednost mora biti veca od 0") BigDecimal vrednost
    ) {
    }

    /** Predlog kursa sa javnog API-ja (frankfurter.dev). */
    public record PredlogKursa(String naziv, BigDecimal vrednost, LocalDate datum, String izvor) {
    }
}
