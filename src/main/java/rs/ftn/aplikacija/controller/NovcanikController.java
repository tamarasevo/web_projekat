package rs.ftn.aplikacija.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import rs.ftn.aplikacija.dto.NovcanikDto;
import rs.ftn.aplikacija.dto.StranicaDto;
import rs.ftn.aplikacija.dto.TransakcijaDto;
import rs.ftn.aplikacija.dto.TransakcijaFilter;
import rs.ftn.aplikacija.security.TrenutniKorisnik;
import rs.ftn.aplikacija.service.NovcanikService;
import rs.ftn.aplikacija.service.TransakcijaService;

import java.util.List;

/** Virtuelni novcanik (2.1). */
@RestController
@RequestMapping("/api/novcanici")
public class NovcanikController {

    private final NovcanikService novcanikService;
    private final TransakcijaService transakcijaService;

    public NovcanikController(NovcanikService novcanikService, TransakcijaService transakcijaService) {
        this.novcanikService = novcanikService;
        this.transakcijaService = transakcijaService;
    }

    /** ?arhiviran=false -> samo aktivni, ?arhiviran=true -> samo arhivirani, bez parametra -> svi. */
    @GetMapping
    public List<NovcanikDto> lista(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                                   @RequestParam(required = false) Boolean arhiviran) {
        return novcanikService.lista(korisnik.id(), arhiviran);
    }

    /** Ukupno i pojedinacno stanje (za dashboard). */
    @GetMapping("/stanje")
    public NovcanikDto.Stanje stanje(@AuthenticationPrincipal TrenutniKorisnik korisnik) {
        return novcanikService.stanje(korisnik.id());
    }

    @GetMapping("/{id}")
    public NovcanikDto jedan(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id) {
        return novcanikService.jedan(id, korisnik.id());
    }

    /** Transakcije novcanika (ukljucujuci dolazne transfere), sa filterima i paginacijom. */
    @GetMapping("/{id}/transakcije")
    public StranicaDto<TransakcijaDto> transakcije(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                                                   @PathVariable Long id,
                                                   TransakcijaFilter filter,
                                                   @RequestParam(defaultValue = "0") int stranica,
                                                   @RequestParam(defaultValue = "20") int velicina,
                                                   @RequestParam(defaultValue = "datum") String sortiraj,
                                                   @RequestParam(defaultValue = "desc") String smer) {
        novcanikService.pronadjiMoj(id, korisnik.id());
        filter.setKorisnikId(korisnik.id());
        filter.setNovcanikId(id);
        return transakcijaService.pretrazi(filter, stranica, velicina, sortiraj, smer);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NovcanikDto kreiraj(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                               @Valid @RequestBody NovcanikDto.Zahtev zahtev) {
        return novcanikService.kreiraj(korisnik.id(), zahtev);
    }

    @PutMapping("/{id}")
    public NovcanikDto izmeni(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id,
                              @Valid @RequestBody NovcanikDto.Zahtev zahtev) {
        return novcanikService.izmeni(id, korisnik.id(), zahtev);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void obrisi(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id) {
        novcanikService.obrisi(id, korisnik.id());
    }

    @PutMapping("/{id}/arhiviraj")
    public NovcanikDto arhiviraj(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id) {
        return novcanikService.postaviArhiviran(id, korisnik.id(), true);
    }

    @PutMapping("/{id}/aktiviraj")
    public NovcanikDto aktiviraj(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id) {
        return novcanikService.postaviArhiviran(id, korisnik.id(), false);
    }
}
