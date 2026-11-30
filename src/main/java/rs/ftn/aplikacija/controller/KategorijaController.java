package rs.ftn.aplikacija.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import rs.ftn.aplikacija.dto.KategorijaDto;
import rs.ftn.aplikacija.entity.klase.enums.Tip;
import rs.ftn.aplikacija.security.TrenutniKorisnik;
import rs.ftn.aplikacija.service.KategorijaService;

import java.util.List;

/** Kategorije prijavljenog korisnika (2.4): njegove sopstvene + njegove kopije predefinisanih. */
@RestController
@RequestMapping("/api/kategorije")
public class KategorijaController {

    private final KategorijaService kategorijaService;

    public KategorijaController(KategorijaService kategorijaService) {
        this.kategorijaService = kategorijaService;
    }

    @GetMapping
    public List<KategorijaDto> lista(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                                     @RequestParam(required = false) Tip tip) {
        return kategorijaService.mojeKategorije(korisnik.id(), tip);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public KategorijaDto kreiraj(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                                 @Valid @RequestBody KategorijaDto.Zahtev zahtev) {
        return kategorijaService.kreiraj(korisnik.id(), zahtev);
    }

    @PutMapping("/{id}")
    public KategorijaDto izmeni(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id,
                                @Valid @RequestBody KategorijaDto.Zahtev zahtev) {
        return kategorijaService.izmeni(id, korisnik.id(), zahtev);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void obrisi(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id) {
        kategorijaService.obrisi(id, korisnik.id());
    }
}
