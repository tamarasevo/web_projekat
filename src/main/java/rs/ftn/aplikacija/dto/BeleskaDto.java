package rs.ftn.aplikacija.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record BeleskaDto(
        Long id,
        String sadrzaj,
        LocalDateTime datumKreiranja,
        Long korisnikId,
        Long autorId,
        String autor
) {

    public record Zahtev(
            @NotBlank(message = "Sadrzaj beleske je obavezan")
            @Size(max = 2000, message = "Beleska moze imati najvise 2000 karaktera") String sadrzaj
    ) {
    }
}
