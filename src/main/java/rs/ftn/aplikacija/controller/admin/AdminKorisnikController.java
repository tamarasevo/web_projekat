package rs.ftn.aplikacija.controller.admin;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import rs.ftn.aplikacija.dto.*;
import rs.ftn.aplikacija.security.TrenutniKorisnik;
import rs.ftn.aplikacija.service.InterneBeleskeService;
import rs.ftn.aplikacija.service.KorisnikService;
import rs.ftn.aplikacija.service.TransakcijaService;

import java.util.List;

/** Upravljanje korisnicima (3.1). Ceo /api/admin/** je dostupan samo ulozi ADMINISTRATOR. */
@RestController
@RequestMapping("/api/admin")
public class AdminKorisnikController {

    private final KorisnikService korisnikService;
    private final TransakcijaService transakcijaService;
    private final InterneBeleskeService beleskeService;

    public AdminKorisnikController(KorisnikService korisnikService, TransakcijaService transakcijaService,
                                   InterneBeleskeService beleskeService) {
        this.korisnikService = korisnikService;
        this.transakcijaService = transakcijaService;
        this.beleskeService = beleskeService;
    }

    @GetMapping("/korisnici")
    public List<KorisnikDto> korisnici(@RequestParam(required = false) String pretraga) {
        return korisnikService.sviKorisnici(pretraga);
    }

    @GetMapping("/korisnici/{id}")
    public KorisnikDto korisnik(@PathVariable Long id) {
        return korisnikService.profil(id);
    }

    @PutMapping("/korisnici/{id}/blokiraj")
    public KorisnikDto blokiraj(@AuthenticationPrincipal TrenutniKorisnik admin, @PathVariable Long id) {
        return korisnikService.postaviBlokiran(id, true, admin.id());
    }

    @PutMapping("/korisnici/{id}/odblokiraj")
    public KorisnikDto odblokiraj(@AuthenticationPrincipal TrenutniKorisnik admin, @PathVariable Long id) {
        return korisnikService.postaviBlokiran(id, false, admin.id());
    }

    /** Pregled transakcija jednog korisnika (sa istim filterima kao /api/admin/transakcije). */
    @GetMapping("/korisnici/{id}/transakcije")
    public StranicaDto<TransakcijaDto> transakcije(@PathVariable Long id, TransakcijaFilter filter,
                                                   @RequestParam(defaultValue = "0") int stranica,
                                                   @RequestParam(defaultValue = "20") int velicina,
                                                   @RequestParam(defaultValue = "datum") String sortiraj,
                                                   @RequestParam(defaultValue = "desc") String smer) {
        korisnikService.pronadji(id);
        filter.setKorisnikId(id);
        return transakcijaService.pretrazi(filter, stranica, velicina, sortiraj, smer);
    }

    // ---- interne beleske ----

    @GetMapping("/korisnici/{id}/beleske")
    public List<BeleskaDto> beleske(@PathVariable Long id) {
        return beleskeService.zaKorisnika(id);
    }

    @PostMapping("/korisnici/{id}/beleske")
    @ResponseStatus(HttpStatus.CREATED)
    public BeleskaDto dodajBelesku(@AuthenticationPrincipal TrenutniKorisnik admin, @PathVariable Long id,
                                   @Valid @RequestBody BeleskaDto.Zahtev zahtev) {
        return beleskeService.dodaj(id, admin.id(), zahtev);
    }

    @PutMapping("/beleske/{id}")
    public BeleskaDto izmeniBelesku(@PathVariable Long id, @Valid @RequestBody BeleskaDto.Zahtev zahtev) {
        return beleskeService.izmeni(id, zahtev);
    }

    @DeleteMapping("/beleske/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void obrisiBelesku(@PathVariable Long id) {
        beleskeService.obrisi(id);
    }
}
