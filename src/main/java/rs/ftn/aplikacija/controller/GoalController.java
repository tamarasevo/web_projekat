package rs.ftn.aplikacija.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import rs.ftn.aplikacija.dto.GoalDto;
import rs.ftn.aplikacija.security.TrenutniKorisnik;
import rs.ftn.aplikacija.service.GoalService;

import java.util.List;

/**
 * Ciljevi stednje (2.5). Uplata na cilj = obicna transakcija (PRIHOD) na stedni novcanik
 * ili transfer (POST /api/transakcije/transfer) sa drugog novcanika na stedni.
 */
@RestController
@RequestMapping("/api/ciljevi")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    public List<GoalDto> lista(@AuthenticationPrincipal TrenutniKorisnik korisnik) {
        return goalService.lista(korisnik.id());
    }

    @GetMapping("/{id}")
    public GoalDto jedan(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id) {
        return goalService.jedan(id, korisnik.id());
    }

    /** Podaci za grafik napretka. */
    @GetMapping("/{id}/napredak")
    public GoalDto.Napredak napredak(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id) {
        return goalService.napredak(id, korisnik.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalDto kreiraj(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                           @Valid @RequestBody GoalDto.Zahtev zahtev) {
        return goalService.kreiraj(korisnik.id(), zahtev);
    }

    @PutMapping("/{id}")
    public GoalDto izmeni(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id,
                          @Valid @RequestBody GoalDto.IzmenaZahtev zahtev) {
        return goalService.izmeni(id, korisnik.id(), zahtev);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void obrisi(@AuthenticationPrincipal TrenutniKorisnik korisnik, @PathVariable Long id) {
        goalService.obrisi(id, korisnik.id());
    }
}
