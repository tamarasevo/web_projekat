package rs.ftn.aplikacija.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import rs.ftn.aplikacija.dto.StranicaDto;
import rs.ftn.aplikacija.dto.TransakcijaDto;
import rs.ftn.aplikacija.dto.TransakcijaFilter;
import rs.ftn.aplikacija.security.TrenutniKorisnik;
import rs.ftn.aplikacija.service.TransakcijaService;

import java.util.List;

/** Licne transakcije (2.2) i ponavljajuce transakcije (2.3). */
@RestController
@RequestMapping("/api/transakcije")
public class TransakcijaController {

    private final TransakcijaService transakcijaService;

    public TransakcijaController(TransakcijaService transakcijaService) {
        this.transakcijaService = transakcijaService;
    }

    /**
     * Lista sa filterima (vidi TransakcijaFilter), sortiranjem (sortiraj=datum|iznos, smer=asc|desc)
     * i paginacijom (stranica, velicina). Pregled po periodu: ?period=NEDELJA&datum=2025-03-12
     */
    @GetMapping
    public StranicaDto<TransakcijaDto> lista(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                                             TransakcijaFilter filter,
                                             @RequestParam(defaultValue = "0") int stranica,
                                             @RequestParam(defaultValue = "20") int velicina,
                                             @RequestParam(defaultValue = "datum") String sortiraj,
                                             @RequestParam(defaultValue = "desc") String smer) {
        filter.setKorisnikId(korisnik.id());
        return transakcijaService.pretrazi(filter, stranica, velicina, sortiraj, smer);
    }

    /** Sve ponavljajuce transakcije (sabloni) korisnika. */
    @GetMapping("/ponavljajuce")
    public List<TransakcijaDto> ponavljajuce(@AuthenticationPrincipal TrenutniKorisnik korisnik) {
        return transakcijaService.ponavljajuce(korisnik.id());
    }

    @GetMapping("/{id}")
    public TransakcijaDto jedna(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id) {
        return transakcijaService.jedna(id, korisnik.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransakcijaDto kreiraj(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                                  @Valid @RequestBody TransakcijaDto.Zahtev zahtev) {
        return transakcijaService.kreiraj(korisnik.id(), zahtev);
    }

    @PostMapping("/transfer")
    @ResponseStatus(HttpStatus.CREATED)
    public TransakcijaDto transfer(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                                   @Valid @RequestBody TransakcijaDto.TransferZahtev zahtev) {
        return transakcijaService.transfer(korisnik.id(), zahtev);
    }

    @PutMapping("/{id}")
    public TransakcijaDto izmeni(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id,
                                 @Valid @RequestBody TransakcijaDto.Zahtev zahtev) {
        return transakcijaService.izmeni(id, korisnik.id(), zahtev);
    }

    /** Ukljucivanje/iskljucivanje ponavljanja: {"aktivno": false} */
    @PutMapping("/{id}/ponavljanje")
    public TransakcijaDto ponavljanje(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id,
                                      @Valid @RequestBody TransakcijaDto.PonavljanjeZahtev zahtev) {
        return transakcijaService.postaviPonavljanje(id, korisnik.id(), zahtev);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void obrisi(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id) {
        transakcijaService.obrisi(id, korisnik.id());
    }
}
