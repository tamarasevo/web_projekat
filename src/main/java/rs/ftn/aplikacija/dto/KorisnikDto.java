package rs.ftn.aplikacija.dto;

import rs.ftn.aplikacija.entity.klase.enums.Uloga;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Podaci o korisniku koji se salju frontendu (bez hesa lozinke). */
public record KorisnikDto(
        Long id,
        String ime,
        String prezime,
        String korisnickoIme,
        String mejl,
        LocalDate datumRodjenja,
        Uloga uloga,
        String profilnaSlika,
        Long valutaId,
        String valuta,
        LocalDate datumRegistracije,
        LocalDateTime poslednjaAktivnost,
        boolean blokiran
) {
}
