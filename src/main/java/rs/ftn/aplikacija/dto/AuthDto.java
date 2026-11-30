package rs.ftn.aplikacija.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class AuthDto {

    private AuthDto() {
    }

    public record RegistracijaZahtev(
            @NotBlank(message = "Ime je obavezno") String ime,
            @NotBlank(message = "Prezime je obavezno") String prezime,
            @NotBlank(message = "Korisnicko ime je obavezno")
            @Size(min = 3, max = 50, message = "Korisnicko ime mora imati 3-50 karaktera") String korisnickoIme,
            @NotBlank(message = "Mejl je obavezan") @Email(message = "Neispravan mejl") String mejl,
            @NotBlank(message = "Lozinka je obavezna")
            @Size(min = 6, message = "Lozinka mora imati najmanje 6 karaktera") String lozinka,
            @Past(message = "Datum rodjenja mora biti u proslosti") LocalDate datumRodjenja,
            /** Podrazumevana valuta; ako nije zadata koristi se RSD. */
            Long valutaId
    ) {
    }

    /** Prijava korisnickim imenom ili mejlom. */
    public record PrijavaZahtev(
            @NotBlank(message = "Korisnicko ime ili mejl je obavezan") String korisnickoIme,
            @NotBlank(message = "Lozinka je obavezna") String lozinka
    ) {
    }

    public record AuthOdgovor(String token, KorisnikDto korisnik) {
    }
}
