package rs.ftn.aplikacija.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.ftn.aplikacija.dto.ValutaDto;
import rs.ftn.aplikacija.service.ValutaService;

import java.util.List;

/** Lista valuta je javna (potrebna i na formi za registraciju). Izmene su u AdminValutaController. */
@RestController
@RequestMapping("/api/valute")
public class ValutaController {

    private final ValutaService valutaService;

    public ValutaController(ValutaService valutaService) {
        this.valutaService = valutaService;
    }

    @GetMapping
    public List<ValutaDto> sve() {
        return valutaService.sve();
    }
}
