package rs.ftn.aplikacija.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import rs.ftn.aplikacija.dto.KorisnikDto;
import rs.ftn.aplikacija.dto.ProfilDto;
import rs.ftn.aplikacija.security.TrenutniKorisnik;
import rs.ftn.aplikacija.service.KorisnikService;

/** Podesavanja i profil prijavljenog korisnika (2.7). */
@RestController
@RequestMapping("/api/profil")
public class ProfilController {

    private final KorisnikService korisnikService;

    public ProfilController(KorisnikService korisnikService) {
        this.korisnikService = korisnikService;
    }

    @GetMapping
    public KorisnikDto profil(@AuthenticationPrincipal TrenutniKorisnik korisnik) {
        return korisnikService.profil(korisnik.id());
    }

    @PutMapping
    public KorisnikDto izmeni(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                              @Valid @RequestBody ProfilDto.IzmenaZahtev zahtev) {
        return korisnikService.izmeniProfil(korisnik.id(), zahtev);
    }

    @PutMapping("/lozinka")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void promeniLozinku(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                               @Valid @RequestBody ProfilDto.PromenaLozinkeZahtev zahtev) {
        korisnikService.promeniLozinku(korisnik.id(), zahtev);
    }

    /** multipart/form-data sa poljem "slika". */
    @PostMapping(value = "/slika", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public KorisnikDto otpremiSliku(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                                    @RequestParam("slika") MultipartFile slika) {
        return korisnikService.otpremiSliku(korisnik.id(), slika);
    }
}
