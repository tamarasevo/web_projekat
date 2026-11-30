package rs.ftn.aplikacija.controller.admin;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import rs.ftn.aplikacija.dto.KategorijaDto;
import rs.ftn.aplikacija.service.KategorijaService;

import java.util.List;

/** Predefinisane (globalne) kategorije (3.2). */
@RestController
@RequestMapping("/api/admin/kategorije")
public class AdminKategorijaController {

    private final KategorijaService kategorijaService;

    public AdminKategorijaController(KategorijaService kategorijaService) {
        this.kategorijaService = kategorijaService;
    }

    @GetMapping
    public List<KategorijaDto> lista() {
        return kategorijaService.globalne();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public KategorijaDto kreiraj(@Valid @RequestBody KategorijaDto.Zahtev zahtev) {
        return kategorijaService.kreirajGlobalnu(zahtev);
    }

    @PutMapping("/{id}")
    public KategorijaDto izmeni(@PathVariable Long id, @Valid @RequestBody KategorijaDto.Zahtev zahtev) {
        return kategorijaService.izmeniGlobalnu(id, zahtev);
    }

    /** Neaktivnu kategoriju novi korisnici ne dobijaju. */
    @PutMapping("/{id}/deaktiviraj")
    public KategorijaDto deaktiviraj(@PathVariable Long id) {
        return kategorijaService.postaviAktivnost(id, false);
    }

    @PutMapping("/{id}/aktiviraj")
    public KategorijaDto aktiviraj(@PathVariable Long id) {
        return kategorijaService.postaviAktivnost(id, true);
    }

    /** Postojeci korisnici zadrzavaju svoju kopiju kategorije. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void obrisi(@PathVariable Long id) {
        kategorijaService.obrisiGlobalnu(id);
    }
}
