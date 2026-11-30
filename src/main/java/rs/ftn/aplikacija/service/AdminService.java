package rs.ftn.aplikacija.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ftn.aplikacija.dto.DashboardDto;
import rs.ftn.aplikacija.dto.StatistikaDto;
import rs.ftn.aplikacija.entity.klase.Korisnik;
import rs.ftn.aplikacija.entity.klase.Novcanik;
import rs.ftn.aplikacija.entity.klase.Transakcija;
import rs.ftn.aplikacija.entity.klase.enums.Uloga;
import rs.ftn.aplikacija.repository.KorisnikRepository;
import rs.ftn.aplikacija.repository.NovcanikRepository;
import rs.ftn.aplikacija.repository.TransakcijaRepository;
import rs.ftn.aplikacija.util.DtoMapper;
import rs.ftn.aplikacija.util.Novac;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Admin dashboard (3.5). Svi novcani iznosi su preracunati u EUR da bi bili uporedivi. */
@Service
@Transactional(readOnly = true)
public class AdminService {

    private final KorisnikRepository korisnikRepository;
    private final NovcanikRepository novcanikRepository;
    private final TransakcijaRepository transakcijaRepository;

    public AdminService(KorisnikRepository korisnikRepository, NovcanikRepository novcanikRepository,
                        TransakcijaRepository transakcijaRepository) {
        this.korisnikRepository = korisnikRepository;
        this.novcanikRepository = novcanikRepository;
        this.transakcijaRepository = transakcijaRepository;
    }

    public DashboardDto dashboard() {
        LocalDateTime sada = LocalDateTime.now();
        LocalDate danas = sada.toLocalDate();

        long ukupnoKorisnika = korisnikRepository.countByUloga(Uloga.KORISNIK);
        Set<Long> aktivni = korisnikRepository
                .findByUlogaAndPoslednjaAktivnostAfter(Uloga.KORISNIK, sada.minusMonths(1)).stream()
                .map(Korisnik::getId).collect(Collectors.toSet());

        BigDecimal ukupnoNovca = BigDecimal.ZERO;
        BigDecimal novacAktivnih = BigDecimal.ZERO;
        for (Novcanik n : novcanikRepository.findAll()) {
            BigDecimal eur = Novac.uEur(n.getTrenutnoStanje(), n.getValuta());
            ukupnoNovca = ukupnoNovca.add(eur);
            if (aktivni.contains(n.getKorisnik().getId())) {
                novacAktivnih = novacAktivnih.add(eur);
            }
        }
        BigDecimal prosek = aktivni.isEmpty() ? BigDecimal.ZERO
                : novacAktivnih.divide(BigDecimal.valueOf(aktivni.size()), 2, RoundingMode.HALF_UP);

        return new DashboardDto(ukupnoKorisnika, aktivni.size(), prosek, ukupnoNovca, "EUR",
                top10(transakcijaRepository.findByDatumTransakcijeBetween(danas.minusDays(30), danas)),
                top10(transakcijaRepository.findByDatumKreiranjaGreaterThanEqual(sada.minusMinutes(2))));
    }

    private List<StatistikaDto.TopTransakcija> top10(List<Transakcija> transakcije) {
        return transakcije.stream()
                .map(t -> new StatistikaDto.TopTransakcija(DtoMapper.transakcija(t),
                        Novac.uEur(t.getIznos(), t.getNovcanik().getValuta()), "EUR"))
                .sorted(Comparator.comparing(StatistikaDto.TopTransakcija::preracunatIznos).reversed())
                .limit(10)
                .toList();
    }
}
