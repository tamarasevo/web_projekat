package rs.ftn.aplikacija.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ftn.aplikacija.dto.GoalDto;
import rs.ftn.aplikacija.entity.klase.Goal;
import rs.ftn.aplikacija.entity.klase.Novcanik;
import rs.ftn.aplikacija.entity.klase.Transakcija;
import rs.ftn.aplikacija.entity.klase.enums.Tip;
import rs.ftn.aplikacija.exception.ApiException;
import rs.ftn.aplikacija.repository.GoalRepository;
import rs.ftn.aplikacija.repository.KorisnikRepository;
import rs.ftn.aplikacija.repository.TransakcijaRepository;
import rs.ftn.aplikacija.util.Novac;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Ciljevi stednje (2.5). Sakupljeni iznos je stanje stednog novcanika, pa se cilj
 * puni obicnim transakcijama na taj novcanik - prihodom ili transferom sa drugog novcanika.
 */
@Service
@Transactional(readOnly = true)
public class GoalService {

    private final GoalRepository goalRepository;
    private final NovcanikService novcanikService;
    private final TransakcijaRepository transakcijaRepository;
    private final KorisnikRepository korisnikRepository;

    public GoalService(GoalRepository goalRepository, NovcanikService novcanikService,
                       TransakcijaRepository transakcijaRepository, KorisnikRepository korisnikRepository) {
        this.goalRepository = goalRepository;
        this.novcanikService = novcanikService;
        this.transakcijaRepository = transakcijaRepository;
        this.korisnikRepository = korisnikRepository;
    }

    public List<GoalDto> lista(Long korisnikId) {
        return goalRepository.findByKorisnikIdOrderByRokAsc(korisnikId).stream().map(this::dto).toList();
    }

    public GoalDto jedan(Long id, Long korisnikId) {
        return dto(pronadjiMoj(id, korisnikId));
    }

    /** Bira se postojeci stedni novcanik ili se pravi novi stedni novcanik. */
    @Transactional
    public GoalDto kreiraj(Long korisnikId, GoalDto.Zahtev z) {
        Novcanik novcanik;
        if (z.novcanikId() != null) {
            novcanik = novcanikService.pronadjiMoj(z.novcanikId(), korisnikId);
            if (!novcanik.isStedni()) {
                throw ApiException.losZahtev("Izabrani novcanik nije stedni");
            }
            if (novcanik.isArhiviran()) {
                throw ApiException.losZahtev("Izabrani novcanik je arhiviran");
            }
        } else if (z.noviNovcanik() != null) {
            novcanik = novcanikService.kreirajEntitet(korisnikId, z.noviNovcanik(), true);
        } else {
            throw ApiException.losZahtev("Izaberite stedni novcanik (novcanikId) ili zadajte novi (noviNovcanik)");
        }
        if (goalRepository.existsByNovcanikId(novcanik.getId())) {
            throw ApiException.konflikt("Novcanik vec ima cilj stednje");
        }
        Goal g = new Goal();
        g.setNaziv(z.naziv().trim());
        g.setCiljniIznos(Novac.zaokruzi(z.ciljniIznos()));
        g.setRok(z.rok());
        g.setDatumKreiranja(LocalDate.now());
        g.setNovcanik(novcanik);
        g.setKorisnik(korisnikRepository.getReferenceById(korisnikId));
        return dto(goalRepository.save(g));
    }

    @Transactional
    public GoalDto izmeni(Long id, Long korisnikId, GoalDto.IzmenaZahtev z) {
        Goal g = pronadjiMoj(id, korisnikId);
        g.setNaziv(z.naziv().trim());
        g.setCiljniIznos(Novac.zaokruzi(z.ciljniIznos()));
        g.setRok(z.rok());
        return dto(g);
    }

    /** Brise se samo cilj - stedni novcanik i novac na njemu ostaju. */
    @Transactional
    public void obrisi(Long id, Long korisnikId) {
        goalRepository.delete(pronadjiMoj(id, korisnikId));
    }

    /** Podaci za grafik: stanje stednog novcanika posle svakog dana u kom je bilo promena. */
    public GoalDto.Napredak napredak(Long id, Long korisnikId) {
        Goal g = pronadjiMoj(id, korisnikId);
        Novcanik n = g.getNovcanik();

        Map<LocalDate, BigDecimal> poDanima = new TreeMap<>();
        BigDecimal stanje = n.getPocetnoStanje();
        poDanima.put(n.getDatumKreiranja(), stanje);
        for (Transakcija t : transakcijaRepository.sveZaNovcanik(n.getId())) {
            stanje = stanje.add(promena(t, n.getId()));
            poDanima.put(t.getDatumTransakcije(), stanje);
        }
        List<GoalDto.Tacka> tacke = new ArrayList<>();
        poDanima.forEach((datum, iznos) -> tacke.add(new GoalDto.Tacka(datum, iznos)));
        return new GoalDto.Napredak(dto(g), tacke);
    }

    private BigDecimal promena(Transakcija t, Long novcanikId) {
        BigDecimal promena = BigDecimal.ZERO;
        if (t.getNovcanik().getId().equals(novcanikId)) {
            promena = t.getTip() == Tip.PRIHOD ? t.getIznos() : t.getIznos().negate();
        }
        if (t.getCiljniNovcanik() != null && t.getCiljniNovcanik().getId().equals(novcanikId)) {
            promena = promena.add(t.getKonvertovaniIznos());
        }
        return promena;
    }

    private Goal pronadjiMoj(Long id, Long korisnikId) {
        return goalRepository.findByIdAndKorisnikId(id, korisnikId)
                .orElseThrow(() -> ApiException.nijePronadjeno("Cilj stednje ne postoji"));
    }

    private GoalDto dto(Goal g) {
        Novcanik n = g.getNovcanik();
        BigDecimal trenutno = n.getTrenutnoStanje();
        BigDecimal cilj = g.getCiljniIznos();
        boolean ostvaren = trenutno.compareTo(cilj) >= 0;
        BigDecimal preostalo = ostvaren ? BigDecimal.ZERO : cilj.subtract(trenutno);
        BigDecimal procenat = Novac.procenat(trenutno.max(BigDecimal.ZERO), cilj).min(BigDecimal.valueOf(100));

        long preostaloDana = ChronoUnit.DAYS.between(LocalDate.now(), g.getRok());
        BigDecimal mesecno;
        if (ostvaren) {
            mesecno = BigDecimal.ZERO;
        } else if (preostaloDana <= 0) {
            mesecno = preostalo;
        } else {
            long meseci = Math.max(1, (long) Math.ceil(preostaloDana / 30.0));
            mesecno = preostalo.divide(BigDecimal.valueOf(meseci), 2, RoundingMode.HALF_UP);
        }
        return new GoalDto(g.getId(), g.getNaziv(), cilj, g.getRok(), g.getDatumKreiranja(),
                n.getId(), n.getNaziv(), n.getValuta().getNaziv(), trenutno, preostalo, procenat,
                Math.max(preostaloDana, 0), ostvaren, !ostvaren && preostaloDana < 0, mesecno);
    }
}
