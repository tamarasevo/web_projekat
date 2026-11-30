package rs.ftn.aplikacija.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ftn.aplikacija.dto.StatistikaDto;
import rs.ftn.aplikacija.dto.TransakcijaFilter;
import rs.ftn.aplikacija.entity.klase.Kategorija;
import rs.ftn.aplikacija.entity.klase.Transakcija;
import rs.ftn.aplikacija.entity.klase.Valuta;
import rs.ftn.aplikacija.entity.klase.enums.Period;
import rs.ftn.aplikacija.entity.klase.enums.Tip;
import rs.ftn.aplikacija.repository.KorisnikRepository;
import rs.ftn.aplikacija.util.DtoMapper;
import rs.ftn.aplikacija.util.Novac;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * Statistika korisnika (2.6). Uvek se filtrira po prijavljenom korisniku, a iznosi iz
 * novcanika u razlicitim valutama se preracunavaju u valutu korisnika.
 * Transferi se ne racunaju kao prihod ni trosak.
 */
@Service
@Transactional(readOnly = true)
public class StatistikaService {

    private final TransakcijaService transakcijaService;
    private final KorisnikRepository korisnikRepository;
    private final ValutaService valutaService;

    public StatistikaService(TransakcijaService transakcijaService, KorisnikRepository korisnikRepository,
                             ValutaService valutaService) {
        this.transakcijaService = transakcijaService;
        this.korisnikRepository = korisnikRepository;
        this.valutaService = valutaService;
    }

    /** Dnevni, nedeljni, mesecni, kvartalni ili godisnji pregled prihoda i troskova. */
    public StatistikaDto.Pregled pregled(Long korisnikId, Period grupisanje, TransakcijaFilter f) {
        Valuta valuta = valutaKorisnika(korisnikId);
        f.setKorisnikId(korisnikId);

        Map<LocalDate, BigDecimal[]> grupe = new TreeMap<>();
        for (Transakcija t : transakcijaService.sveFiltrirane(f)) {
            if (t.jeTransfer()) {
                continue;
            }
            BigDecimal[] sume = grupe.computeIfAbsent(grupisanje.pocetak(t.getDatumTransakcije()),
                    d -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            BigDecimal iznos = Novac.konvertuj(t.getIznos(), t.getNovcanik().getValuta(), valuta);
            int i = t.getTip() == Tip.PRIHOD ? 0 : 1;
            sume[i] = sume[i].add(iznos);
        }

        List<StatistikaDto.PeriodStavka> periodi = new ArrayList<>();
        BigDecimal ukupnoPrihodi = BigDecimal.ZERO;
        BigDecimal ukupnoTroskovi = BigDecimal.ZERO;
        for (Map.Entry<LocalDate, BigDecimal[]> e : grupe.entrySet()) {
            BigDecimal prihodi = e.getValue()[0];
            BigDecimal troskovi = e.getValue()[1];
            periodi.add(new StatistikaDto.PeriodStavka(grupisanje.oznaka(e.getKey()), e.getKey(),
                    grupisanje.kraj(e.getKey()), prihodi, troskovi, prihodi.subtract(troskovi)));
            ukupnoPrihodi = ukupnoPrihodi.add(prihodi);
            ukupnoTroskovi = ukupnoTroskovi.add(troskovi);
        }
        return new StatistikaDto.Pregled(naziv(valuta), ukupnoPrihodi, ukupnoTroskovi,
                ukupnoPrihodi.subtract(ukupnoTroskovi), periodi);
    }

    /** Za graficki prikaz po kategorijama (podrazumevano troskovi). */
    public StatistikaDto.PoKategorijama poKategorijama(Long korisnikId, TransakcijaFilter f) {
        Valuta valuta = valutaKorisnika(korisnikId);
        f.setKorisnikId(korisnikId);
        if (f.getTip() == null || f.getTip() == Tip.TRANSFER) {
            f.setTip(Tip.TROSAK);
        }

        Map<Long, String> nazivi = new HashMap<>();
        Map<Long, BigDecimal> sume = new HashMap<>();
        Map<Long, Long> brojevi = new HashMap<>();
        for (Transakcija t : transakcijaService.sveFiltrirane(f)) {
            Kategorija k = t.getKategorija();
            if (k == null) {
                continue;
            }
            nazivi.put(k.getId(), k.getNaziv());
            sume.merge(k.getId(), Novac.konvertuj(t.getIznos(), t.getNovcanik().getValuta(), valuta), BigDecimal::add);
            brojevi.merge(k.getId(), 1L, Long::sum);
        }
        BigDecimal ukupno = sume.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        List<StatistikaDto.KategorijaStavka> stavke = sume.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
                .map(e -> new StatistikaDto.KategorijaStavka(e.getKey(), nazivi.get(e.getKey()), e.getValue(),
                        brojevi.get(e.getKey()), Novac.procenat(e.getValue(), ukupno)))
                .toList();
        return new StatistikaDto.PoKategorijama(naziv(valuta), f.getTip(), ukupno, stavke);
    }

    /** Top 10 najvecih troskova za zadati period/filter. */
    public List<StatistikaDto.TopTransakcija> topTroskovi(Long korisnikId, TransakcijaFilter f) {
        Valuta valuta = valutaKorisnika(korisnikId);
        f.setKorisnikId(korisnikId);
        f.setTip(Tip.TROSAK);
        return transakcijaService.sveFiltrirane(f).stream()
                .map(t -> new StatistikaDto.TopTransakcija(DtoMapper.transakcija(t),
                        Novac.konvertuj(t.getIznos(), t.getNovcanik().getValuta(), valuta), naziv(valuta)))
                .sorted(Comparator.comparing(StatistikaDto.TopTransakcija::preracunatIznos).reversed())
                .limit(10)
                .toList();
    }

    private Valuta valutaKorisnika(Long korisnikId) {
        return valutaService.valutaZaPrikaz(korisnikRepository.findById(korisnikId).orElse(null));
    }

    private static String naziv(Valuta v) {
        return v != null ? v.getNaziv() : null;
    }
}
