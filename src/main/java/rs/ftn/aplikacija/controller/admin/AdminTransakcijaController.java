package rs.ftn.aplikacija.controller.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import rs.ftn.aplikacija.dto.StranicaDto;
import rs.ftn.aplikacija.dto.TransakcijaDto;
import rs.ftn.aplikacija.dto.TransakcijaFilter;
import rs.ftn.aplikacija.service.TransakcijaService;

/**
 * Monitoring (3.4): sve transakcije svih korisnika.
 * Filteri: korisnikId, kategorijaId, kategorijaNaziv, minIznos, maxIznos, datumOd, datumDo, tip...
 * Sortiranje: sortiraj=datum|iznos, smer=asc|desc.
 */
@RestController
@RequestMapping("/api/admin/transakcije")
public class AdminTransakcijaController {

    private final TransakcijaService transakcijaService;

    public AdminTransakcijaController(TransakcijaService transakcijaService) {
        this.transakcijaService = transakcijaService;
    }

    @GetMapping
    public StranicaDto<TransakcijaDto> sve(TransakcijaFilter filter,
                                           @RequestParam(defaultValue = "0") int stranica,
                                           @RequestParam(defaultValue = "20") int velicina,
                                           @RequestParam(defaultValue = "datum") String sortiraj,
                                           @RequestParam(defaultValue = "desc") String smer) {
        return transakcijaService.pretrazi(filter, stranica, velicina, sortiraj, smer);
    }
}
