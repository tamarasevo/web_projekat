package rs.ftn.aplikacija.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class ProfilDto {

    private ProfilDto() {
    }

    /** Izmena licnih podataka (lozinka i slika se menjaju posebnim endpointima). */
    public record IzmenaZahtev(
            @NotBlank(message = "Ime je obavezno") String ime,
            @NotBlank(message = "Prezime je obavezno") String prezime,
            @NotBlank(message = "Korisnicko ime je obavezno")
            @Size(min = 3, max = 50, message = "Korisnicko ime mora imati 3-50 karaktera") String korisnickoIme,
            @NotBlank(message = "Mejl je obavezan") @Email(message = "Neispravan mejl") String mejl,
            @Past(message = "Datum rodjenja mora biti u proslosti") LocalDate datumRodjenja,
            Long valutaId
    ) {
    }

    public record PromenaLozinkeZahtev(
            @NotBlank(message = "Stara lozinka je obavezna") String staraLozinka,
            @NotBlank(message = "Nova lozinka je obavezna")
            @Size(min = 6, message = "Lozinka mora imati najmanje 6 karaktera") String novaLozinka
    ) {
    }
}
