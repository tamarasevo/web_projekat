package rs.ftn.aplikacija.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import rs.ftn.aplikacija.dto.ValutaDto;
import rs.ftn.aplikacija.entity.klase.Korisnik;
import rs.ftn.aplikacija.entity.klase.Valuta;
import rs.ftn.aplikacija.exception.ApiException;
import rs.ftn.aplikacija.repository.KorisnikRepository;
import rs.ftn.aplikacija.repository.NovcanikRepository;
import rs.ftn.aplikacija.repository.ValutaRepository;
import rs.ftn.aplikacija.util.DtoMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ValutaService {

    private final ValutaRepository valutaRepository;
    private final NovcanikRepository novcanikRepository;
    private final KorisnikRepository korisnikRepository;
    private final RestClient frankfurter;

    public ValutaService(ValutaRepository valutaRepository, NovcanikRepository novcanikRepository,
                         KorisnikRepository korisnikRepository, @Value("${app.frankfurter.url}") String frankfurterUrl) {
        this.valutaRepository = valutaRepository;
        this.novcanikRepository = novcanikRepository;
        this.korisnikRepository = korisnikRepository;
        this.frankfurter = RestClient.builder().baseUrl(frankfurterUrl).build();
    }

    public List<ValutaDto> sve() {
        return valutaRepository.findAllByOrderByNazivAsc().stream().map(DtoMapper::valuta).toList();
    }

    public Valuta pronadji(Long id) {
        return valutaRepository.findById(id)
                .orElseThrow(() -> ApiException.nijePronadjeno("Valuta ne postoji"));
    }

    /** Valuta u kojoj se korisniku prikazuju ukupni iznosi (njegova valuta, inace EUR). */
    public Valuta valutaZaPrikaz(Korisnik korisnik) {
        if (korisnik != null && korisnik.getValuta() != null) {
            return korisnik.getValuta();
        }
        return valutaRepository.findByNazivIgnoreCase("EUR").orElse(null);
    }

    // ---------------- administrator (3.3) ----------------

    @Transactional
    public ValutaDto dodaj(ValutaDto.Zahtev z) {
        String naziv = z.naziv().trim().toUpperCase();
        if (valutaRepository.existsByNazivIgnoreCase(naziv)) {
            throw ApiException.konflikt("Valuta " + naziv + " vec postoji");
        }
        return DtoMapper.valuta(valutaRepository.save(new Valuta(naziv, z.vrednost())));
    }

    @Transactional
    public ValutaDto izmeni(Long id, ValutaDto.Zahtev z) {
        Valuta v = pronadji(id);
        String naziv = z.naziv().trim().toUpperCase();
        if (valutaRepository.existsByNazivIgnoreCaseAndIdNot(naziv, id)) {
            throw ApiException.konflikt("Valuta " + naziv + " vec postoji");
        }
        v.setNaziv(naziv);
        v.setVrednost(z.vrednost());
        return DtoMapper.valuta(v);
    }

    @Transactional
    public void obrisi(Long id) {
        Valuta v = pronadji(id);
        if (novcanikRepository.existsByValutaId(id) || korisnikRepository.existsByValutaId(id)) {
            throw ApiException.konflikt("Valuta se koristi i ne moze se obrisati");
        }
        valutaRepository.delete(v);
    }

    /** Bonus: predlog kursa (koliko jedinica valute vredi 1 EUR) sa frankfurter.dev. */
    public ValutaDto.PredlogKursa predlogKursa(String naziv) {
        String kod = naziv.trim().toUpperCase();
        if ("EUR".equals(kod)) {
            return new ValutaDto.PredlogKursa("EUR", BigDecimal.ONE, LocalDate.now(), "osnovna valuta");
        }
        try {
            Map<?, ?> odgovor = frankfurter.get()
                    .uri(u -> u.path("/latest").queryParam("base", "EUR").queryParam("symbols", kod).build())
                    .retrieve()
                    .body(Map.class);
            Object kursevi = odgovor != null ? odgovor.get("rates") : null;
            if (!(kursevi instanceof Map<?, ?> mapa) || mapa.get(kod) == null) {
                throw nepodrzana(kod);
            }
            LocalDate datum = odgovor.get("date") != null
                    ? LocalDate.parse(odgovor.get("date").toString()) : LocalDate.now();
            return new ValutaDto.PredlogKursa(kod, new BigDecimal(mapa.get(kod).toString()), datum, "frankfurter.dev");
        } catch (HttpClientErrorException e) {
            throw nepodrzana(kod);
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Javni API za kurseve trenutno nije dostupan");
        }
    }

    private ApiException nepodrzana(String kod) {
        return ApiException.nijePronadjeno("Javni API nema kurs za valutu " + kod + " - unesite vrednost rucno");
    }
}
