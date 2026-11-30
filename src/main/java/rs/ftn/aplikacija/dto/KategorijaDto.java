package rs.ftn.aplikacija.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import rs.ftn.aplikacija.entity.klase.enums.Tip;

public record KategorijaDto(Long id, String naziv, Tip tip, boolean predefinisan, boolean aktivna) {

    public record Zahtev(
            @NotBlank(message = "Naziv kategorije je obavezan") String naziv,
            @NotNull(message = "Tip kategorije je obavezan (PRIHOD ili TROSAK)") Tip tip
    ) {
    }
}
