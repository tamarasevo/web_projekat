package rs.ftn.aplikacija.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import rs.ftn.aplikacija.dto.AuthDto;
import rs.ftn.aplikacija.dto.GoalDto;
import rs.ftn.aplikacija.dto.NovcanikDto;
import rs.ftn.aplikacija.dto.TransakcijaDto;
import rs.ftn.aplikacija.entity.klase.Kategorija;
import rs.ftn.aplikacija.entity.klase.Korisnik;
import rs.ftn.aplikacija.entity.klase.Valuta;
import rs.ftn.aplikacija.entity.klase.enums.Tip;
import rs.ftn.aplikacija.entity.klase.enums.Ucestalost;
import rs.ftn.aplikacija.entity.klase.enums.Uloga;
import rs.ftn.aplikacija.repository.KategorijaRepository;
import rs.ftn.aplikacija.repository.KorisnikRepository;
import rs.ftn.aplikacija.repository.ValutaRepository;
import rs.ftn.aplikacija.service.AuthService;
import rs.ftn.aplikacija.service.GoalService;
import rs.ftn.aplikacija.service.NovcanikService;
import rs.ftn.aplikacija.service.TransakcijaService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Pocetni podaci pri pokretanju (samo ako vec ne postoje):
 * valute, predefinisane kategorije, administrator (admin / admin123)
 * i demo korisnik sa primerima (pera / pera123) - iskljucuje se sa app.demo-podaci=false.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ValutaRepository valutaRepository;
    private final KategorijaRepository kategorijaRepository;
    private final KorisnikRepository korisnikRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final NovcanikService novcanikService;
    private final TransakcijaService transakcijaService;
    private final GoalService goalService;
    private final boolean demoPodaci;

    public DataSeeder(ValutaRepository valutaRepository, KategorijaRepository kategorijaRepository,
                      KorisnikRepository korisnikRepository, PasswordEncoder passwordEncoder,
                      AuthService authService, NovcanikService novcanikService,
                      TransakcijaService transakcijaService, GoalService goalService,
                      @Value("${app.demo-podaci:true}") boolean demoPodaci) {
        this.valutaRepository = valutaRepository;
        this.kategorijaRepository = kategorijaRepository;
        this.korisnikRepository = korisnikRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.novcanikService = novcanikService;
        this.transakcijaService = transakcijaService;
        this.goalService = goalService;
        this.demoPodaci = demoPodaci;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (valutaRepository.count() == 0) {
            valutaRepository.saveAll(List.of(
                    new Valuta("EUR", new BigDecimal("1")),
                    new Valuta("RSD", new BigDecimal("117.20")),
                    new Valuta("USD", new BigDecimal("1.08")),
                    new Valuta("CHF", new BigDecimal("0.94")),
                    new Valuta("GBP", new BigDecimal("0.84"))));
            log.info("Kreirane pocetne valute");
        }

        if (kategorijaRepository.countByKorisnikIsNull() == 0) {
            List<Kategorija> globalne = List.of(
                    new Kategorija("Hrana", Tip.TROSAK, true, null),
                    new Kategorija("Zabava", Tip.TROSAK, true, null),
                    new Kategorija("Domaćinstvo", Tip.TROSAK, true, null),
                    new Kategorija("Investicije", Tip.TROSAK, true, null),
                    new Kategorija("Prevoz", Tip.TROSAK, true, null),
                    new Kategorija("Zdravlje", Tip.TROSAK, true, null),
                    new Kategorija("Računi", Tip.TROSAK, true, null),
                    new Kategorija("Plata", Tip.PRIHOD, true, null),
                    new Kategorija("Honorari", Tip.PRIHOD, true, null),
                    new Kategorija("Pokloni", Tip.PRIHOD, true, null));
            kategorijaRepository.saveAll(globalne);
            log.info("Kreirane predefinisane kategorije");
        }

        if (!korisnikRepository.existsByKorisnickoImeIgnoreCase("admin")) {
            Korisnik admin = new Korisnik();
            admin.setIme("Admin");
            admin.setPrezime("Administrator");
            admin.setKorisnickoIme("admin");
            admin.setMejl("admin@finansije.rs");
            admin.setLozinkaHash(passwordEncoder.encode("admin123"));
            admin.setUloga(Uloga.ADMINISTRATOR);
            admin.setValuta(valutaRepository.findByNazivIgnoreCase("EUR").orElse(null));
            admin.setDatumRegistracije(LocalDate.now());
            korisnikRepository.save(admin);
            log.info("Kreiran administrator: admin / admin123");
        }

        if (demoPodaci && !korisnikRepository.existsByKorisnickoImeIgnoreCase("pera")) {
            demoKorisnik();
            log.info("Kreiran demo korisnik: pera / pera123");
        }
    }

    private void demoKorisnik() {
        Valuta rsd = valutaRepository.findByNazivIgnoreCase("RSD").orElseThrow();
        Valuta eur = valutaRepository.findByNazivIgnoreCase("EUR").orElseThrow();
        LocalDate danas = LocalDate.now();

        Long id = authService.registracija(new AuthDto.RegistracijaZahtev("Petar", "Petrović", "pera",
                "pera@primer.rs", "pera123", LocalDate.of(1998, 5, 12), rsd.getId())).korisnik().id();
        Map<String, Long> kat = kategorijaRepository.findByKorisnikIdOrderByTipAscNazivAsc(id).stream()
                .collect(Collectors.toMap(Kategorija::getNaziv, Kategorija::getId, (a, b) -> a));

        NovcanikDto tekuci = novcanikService.kreiraj(id,
                new NovcanikDto.Zahtev("Tekući račun", new BigDecimal("45000"), rsd.getId(), false));
        NovcanikDto devizni = novcanikService.kreiraj(id,
                new NovcanikDto.Zahtev("Devizni račun", new BigDecimal("300"), eur.getId(), false));

        // ponavljajuce transakcije sa datumom u proslosti - propusteni meseci se odmah generisu
        LocalDate pocetak = danas.minusMonths(2).withDayOfMonth(1);
        transakcijaService.kreiraj(id, new TransakcijaDto.Zahtev("Plata", new BigDecimal("95000"), Tip.PRIHOD,
                kat.get("Plata"), tekuci.id(), pocetak, true, Ucestalost.MESECNA));
        transakcijaService.kreiraj(id, new TransakcijaDto.Zahtev("Kirija", new BigDecimal("30000"), Tip.TROSAK,
                kat.get("Domaćinstvo"), tekuci.id(), pocetak.plusDays(4), true, Ucestalost.MESECNA));

        transakcijaService.kreiraj(id, new TransakcijaDto.Zahtev("Nedeljna kupovina", new BigDecimal("6500"),
                Tip.TROSAK, kat.get("Hrana"), tekuci.id(), danas.minusDays(3), false, null));
        transakcijaService.kreiraj(id, new TransakcijaDto.Zahtev("Restoran", new BigDecimal("3200"),
                Tip.TROSAK, kat.get("Zabava"), tekuci.id(), danas.minusDays(10), false, null));
        transakcijaService.kreiraj(id, new TransakcijaDto.Zahtev("Gorivo", new BigDecimal("5000"),
                Tip.TROSAK, kat.get("Prevoz"), tekuci.id(), danas.minusDays(5), false, null));
        transakcijaService.kreiraj(id, new TransakcijaDto.Zahtev("Koncert", new BigDecimal("40"),
                Tip.TROSAK, kat.get("Zabava"), devizni.id(), danas.minusDays(1), false, null));

        GoalDto cilj = goalService.kreiraj(id, new GoalDto.Zahtev("Letovanje u Grčkoj", new BigDecimal("1500"),
                danas.plusMonths(6), null,
                new NovcanikDto.Zahtev("Štednja - letovanje", BigDecimal.ZERO, eur.getId(), true)));

        transakcijaService.transfer(id, new TransakcijaDto.TransferZahtev("Uplata za letovanje",
                new BigDecimal("100"), devizni.id(), cilj.novcanikId(), danas.minusDays(20), false, null));
        transakcijaService.transfer(id, new TransakcijaDto.TransferZahtev("Uplata za letovanje",
                new BigDecimal("23440"), tekuci.id(), cilj.novcanikId(), danas.minusDays(2), false, null));
    }
}
