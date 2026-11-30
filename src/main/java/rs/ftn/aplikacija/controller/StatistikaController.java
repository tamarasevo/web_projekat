package rs.ftn.aplikacija.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import rs.ftn.aplikacija.dto.NovcanikDto;
import rs.ftn.aplikacija.dto.StatistikaDto;
import rs.ftn.aplikacija.dto.TransakcijaFilter;
import rs.ftn.aplikacija.entity.klase.enums.Period;
import rs.ftn.aplikacija.security.TrenutniKorisnik;
import rs.ftn.aplikacija.service.NovcanikService;
import rs.ftn.aplikacija.service.StatistikaService;

import java.util.List;

/**
 * Statistika (2.6). Svi endpointi primaju iste filtere kao lista transakcija
 * (datumOd, datumDo, kategorijaId, minIznos, maxIznos, novcanikId, period, datum...).
 */
@RestController
@RequestMapping("/api/statistika")
public class StatistikaController {

    private final StatistikaService statistikaService;
    private final NovcanikService novcanikService;

    public StatistikaController(StatistikaService statistikaService, NovcanikService novcanikService) {
        this.statistikaService = statistikaService;
        this.novcanikService = novcanikService;
    }

    /** ?grupisanje=DAN|NEDELJA|MESEC|KVARTAL|GODINA */
    @GetMapping("/pregled")
    public StatistikaDto.Pregled pregled(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                                         @RequestParam(defaultValue = "MESEC") Period grupisanje,
                                         TransakcijaFilter filter) {
        return statistikaService.pregled(korisnik.id(), grupisanje, filter);
    }

    /** ?tip=TROSAK (podrazumevano) ili ?tip=PRIHOD */
    @GetMapping("/po-kategorijama")
    public StatistikaDto.PoKategorijama poKategorijama(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                                                       TransakcijaFilter filter) {
        return statistikaService.poKategorijama(korisnik.id(), filter);
    }

    @GetMapping("/top-troskovi")
    public List<StatistikaDto.TopTransakcija> topTroskovi(@AuthenticationPrincipal TrenutniKorisnik korisnik,
                                                          TransakcijaFilter filter) {
        return statistikaService.topTroskovi(korisnik.id(), filter);
    }

    /** Ukupno i pojedinacno stanje novcanika. */
    @GetMapping("/stanje")
    public NovcanikDto.Stanje stanje(@AuthenticationPrincipal TrenutniKorisnik korisnik) {
        return novcanikService.stanje(korisnik.id());
    }
}
