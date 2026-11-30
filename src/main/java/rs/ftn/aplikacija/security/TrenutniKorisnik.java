package rs.ftn.aplikacija.security;

import rs.ftn.aplikacija.entity.klase.enums.Uloga;

/**
 * Prijavljeni korisnik. U kontroleru se dobija sa @AuthenticationPrincipal TrenutniKorisnik korisnik,
 * pa se ID korisnika nikad ne salje kroz URL (korisnik ne moze pristupiti tudjim podacima).
 */
public record TrenutniKorisnik(Long id, String korisnickoIme, Uloga uloga) {
}
