package rs.ftn.aplikacija.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ftn.aplikacija.dto.AuthDto;
import rs.ftn.aplikacija.entity.klase.Korisnik;
import rs.ftn.aplikacija.entity.klase.Valuta;
import rs.ftn.aplikacija.entity.klase.enums.Uloga;
import rs.ftn.aplikacija.exception.ApiException;
import rs.ftn.aplikacija.repository.KorisnikRepository;
import rs.ftn.aplikacija.repository.ValutaRepository;
import rs.ftn.aplikacija.security.JwtService;
import rs.ftn.aplikacija.util.DtoMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@Transactional
public class AuthService {

    private final KorisnikRepository korisnikRepository;
    private final ValutaRepository valutaRepository;
    private final KategorijaService kategorijaService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(KorisnikRepository korisnikRepository, ValutaRepository valutaRepository,
                       KategorijaService kategorijaService, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.korisnikRepository = korisnikRepository;
        this.valutaRepository = valutaRepository;
        this.kategorijaService = kategorijaService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthDto.AuthOdgovor registracija(AuthDto.RegistracijaZahtev z) {
        String korisnickoIme = z.korisnickoIme().trim();
        String mejl = z.mejl().trim().toLowerCase();
        if (korisnikRepository.existsByKorisnickoImeIgnoreCase(korisnickoIme)) {
            throw ApiException.konflikt("Korisnicko ime je zauzeto");
        }
        if (korisnikRepository.existsByMejlIgnoreCase(mejl)) {
            throw ApiException.konflikt("Mejl je vec u upotrebi");
        }
        Valuta valuta = z.valutaId() != null
                ? valutaRepository.findById(z.valutaId())
                .orElseThrow(() -> ApiException.losZahtev("Izabrana valuta ne postoji"))
                : valutaRepository.findByNazivIgnoreCase("RSD").orElse(null);

        Korisnik k = new Korisnik();
        k.setIme(z.ime().trim());
        k.setPrezime(z.prezime().trim());
        k.setKorisnickoIme(korisnickoIme);
        k.setMejl(mejl);
        k.setLozinkaHash(passwordEncoder.encode(z.lozinka()));
        k.setDatumRodjenja(z.datumRodjenja());
        k.setUloga(Uloga.KORISNIK);
        k.setValuta(valuta);
        k.setDatumRegistracije(LocalDate.now());
        k.setPoslednjaAktivnost(LocalDateTime.now());
        korisnikRepository.save(k);

        kategorijaService.dodeliPredefinisane(k);
        return new AuthDto.AuthOdgovor(jwtService.generisi(k), DtoMapper.korisnik(k));
    }

    public AuthDto.AuthOdgovor prijava(AuthDto.PrijavaZahtev z) {
        String unos = z.korisnickoIme().trim();
        Korisnik k = korisnikRepository.findByKorisnickoImeIgnoreCase(unos)
                .or(() -> korisnikRepository.findByMejlIgnoreCase(unos))
                .orElseThrow(() -> ApiException.neautorizovan("Pogresno korisnicko ime ili lozinka"));
        if (!passwordEncoder.matches(z.lozinka(), k.getLozinkaHash())) {
            throw ApiException.neautorizovan("Pogresno korisnicko ime ili lozinka");
        }
        if (k.isBlokiran()) {
            throw ApiException.zabranjeno("Vas nalog je blokiran. Obratite se administratoru.");
        }
        k.setPoslednjaAktivnost(LocalDateTime.now());
        return new AuthDto.AuthOdgovor(jwtService.generisi(k), DtoMapper.korisnik(k));
    }
}
