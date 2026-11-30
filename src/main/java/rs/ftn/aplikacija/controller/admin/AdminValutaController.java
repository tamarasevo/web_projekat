package rs.ftn.aplikacija.controller.admin;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import rs.ftn.aplikacija.dto.ValutaDto;
import rs.ftn.aplikacija.service.ValutaService;

/** Valute i kursna lista (3.3). Lista valuta je na javnom GET /api/valute. */
@RestController
@RequestMapping("/api/admin/valute")
public class AdminValutaController {

    private final ValutaService valutaService;

    public AdminValutaController(ValutaService valutaService) {
        this.valutaService = valutaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ValutaDto dodaj(@Valid @RequestBody ValutaDto.Zahtev zahtev) {
        return valutaService.dodaj(zahtev);
    }

    @PutMapping("/{id}")
    public ValutaDto izmeni(@PathVariable Long id, @Valid @RequestBody ValutaDto.Zahtev zahtev) {
        return valutaService.izmeni(id, zahtev);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void obrisi(@PathVariable Long id) {
        valutaService.obrisi(id);
    }

    /** Bonus: predlog kursa sa frankfurter.dev, npr. ?naziv=USD */
    @GetMapping("/predlog")
    public ValutaDto.PredlogKursa predlog(@RequestParam String naziv) {
        return valutaService.predlogKursa(naziv);
    }
}
