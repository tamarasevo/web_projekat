package rs.ftn.aplikacija.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.ftn.aplikacija.service.KorisnikService;

import java.util.Map;

/** Endpointi dostupni neprijavljenim korisnicima (1). */
@RestController
@RequestMapping("/api/javno")
public class JavnoController {

    private final KorisnikService korisnikService;

    public JavnoController(KorisnikService korisnikService) {
        this.korisnikService = korisnikService;
    }

    /** Samo broj registrovanih korisnika, bez ikakvih podataka o njima. */
    @GetMapping("/broj-korisnika")
    public Map<String, Long> brojKorisnika() {
        return Map.of("brojKorisnika", korisnikService.brojRegistrovanih());
    }
}
