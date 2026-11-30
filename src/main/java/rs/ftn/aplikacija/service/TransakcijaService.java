package rs.ftn.aplikacija.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ftn.aplikacija.dto.StranicaDto;
import rs.ftn.aplikacija.dto.TransakcijaDto;
import rs.ftn.aplikacija.dto.TransakcijaFilter;
import rs.ftn.aplikacija.entity.klase.Kategorija;
import rs.ftn.aplikacija.entity.klase.Novcanik;
import rs.ftn.aplikacija.entity.klase.Transakcija;
import rs.ftn.aplikacija.entity.klase.enums.Tip;
import rs.ftn.aplikacija.entity.klase.enums.Ucestalost;
import rs.ftn.aplikacija.exception.ApiException;
import rs.ftn.aplikacija.repository.TransakcijaRepository;
import rs.ftn.aplikacija.repository.TransakcijaSpecifikacije;
import rs.ftn.aplikacija.util.DtoMapper;
import rs.ftn.aplikacija.util.Novac;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TransakcijaService {

    private static final int MAX_VELICINA_STRANICE = 100;

    private final TransakcijaRepository transakcijaRepository;
    private final NovcanikService novcanikService;
    private final KategorijaService kategorijaService;

    public TransakcijaService(TransakcijaRepository transakcijaRepository, NovcanikService novcanikService,
                              KategorijaService kategorijaService) {
        this.transakcijaRepository = transakcijaRepository;
        this.novcanikService = novcanikService;
        this.kategorijaService = kategorijaService;
    }

    // ---------------- pregled (2.2, 3.4) ----------------

    /** Filtriranje + sortiranje (po datumu ili iznosu) + paginacija. */
    public StranicaDto<TransakcijaDto> pretrazi(TransakcijaFilter f, int stranica, int velicina,
                                                String sortiraj, String smer) {
        f.primeniPeriod();
        Sort.Direction pravac = "asc".equalsIgnoreCase(smer) ? Sort.Direction.ASC : Sort.Direction.DESC;
        String polje = "iznos".equalsIgnoreCase(sortiraj) ? "iznos" : "datumTransakcije";
        Sort sort = Sort.by(pravac, polje).and(Sort.by(pravac, "datumKreiranja")).and(Sort.by(pravac, "id"));
        Pageable pageable = PageRequest.of(Math.max(stranica, 0),
                Math.min(Math.max(velicina, 1), MAX_VELICINA_STRANICE), sort);
        return StranicaDto.od(transakcijaRepository
                .findAll(TransakcijaSpecifikacije.filter(f), pageable)
                .map(DtoMapper::transakcija));
    }

    /** Sve transakcije koje zadovoljavaju filter (za statistiku). */
    public List<Transakcija> sveFiltrirane(TransakcijaFilter f) {
        f.primeniPeriod();
        return transakcijaRepository.findAll(TransakcijaSpecifikacije.filter(f));
    }

    public TransakcijaDto jedna(Long id, Long korisnikId) {
        return DtoMapper.transakcija(pronadjiMoju(id, korisnikId));
    }

    public List<TransakcijaDto> ponavljajuce(Long korisnikId) {
        return transakcijaRepository.findByKorisnikIdAndPonavljajucaTrueOrderByDatumTransakcijeDesc(korisnikId)
                .stream().map(DtoMapper::transakcija).toList();
    }

    // ---------------- kreiranje i izmena (2.2, 2.3) ----------------

    @Transactional
    public TransakcijaDto kreiraj(Long korisnikId, TransakcijaDto.Zahtev z) {
        proveriPrihodIliTrosak(z.tip());
        Novcanik novcanik = aktivanNovcanik(z.novcanikId(), korisnikId);
        Kategorija kategorija = kategorijaZaTip(z.kategorijaId(), z.tip(), korisnikId);

        Transakcija t = new Transakcija();
        t.setNaziv(z.naziv().trim());
        t.setIznos(Novac.zaokruzi(z.iznos()));
        t.setTip(z.tip());
        t.setKategorija(kategorija);
        t.setNovcanik(novcanik);
        t.setKorisnik(novcanik.getKorisnik());
        t.setDatumTransakcije(z.datumTransakcije() != null ? z.datumTransakcije() : LocalDate.now());
        t.setDatumKreiranja(LocalDateTime.now());
        podesiPonavljanje(t, z.ponavljajuca(), z.ucestalost());

        primeniEfekat(t, 1);
        transakcijaRepository.save(t);
        // ako je datum u proslosti, odmah se generisu propustena ponavljanja
        generisiZaSablon(t, LocalDate.now());
        return DtoMapper.transakcija(t);
    }

    /** Transfer izmedju novcanika sa konverzijom valuta (npr. 1 EUR -> 117.20 RSD). */
    @Transactional
    public TransakcijaDto transfer(Long korisnikId, TransakcijaDto.TransferZahtev z) {
        if (z.izNovcanikId().equals(z.uNovcanikId())) {
            throw ApiException.losZahtev("Izvorni i ciljni novcanik moraju biti razliciti");
        }
        Novcanik iz = aktivanNovcanik(z.izNovcanikId(), korisnikId);
        Novcanik u = aktivanNovcanik(z.uNovcanikId(), korisnikId);
        BigDecimal iznos = Novac.zaokruzi(z.iznos());

        Transakcija t = new Transakcija();
        t.setNaziv(z.naziv() != null && !z.naziv().isBlank()
                ? z.naziv().trim() : "Transfer: " + iz.getNaziv() + " -> " + u.getNaziv());
        t.setIznos(iznos);
        t.setTip(Tip.TRANSFER);
        t.setNovcanik(iz);
        t.setCiljniNovcanik(u);
        t.setKonvertovaniIznos(Novac.konvertuj(iznos, iz.getValuta(), u.getValuta()));
        t.setKorisnik(iz.getKorisnik());
        t.setDatumTransakcije(z.datumTransakcije() != null ? z.datumTransakcije() : LocalDate.now());
        t.setDatumKreiranja(LocalDateTime.now());
        podesiPonavljanje(t, z.ponavljajuca(), z.ucestalost());

        primeniEfekat(t, 1);
        transakcijaRepository.save(t);
        generisiZaSablon(t, LocalDate.now());
        return DtoMapper.transakcija(t);
    }

    /**
     * Izmena prihoda/troska: ponisti se stari uticaj na stanje i primeni novi.
     * Ponavljanje se menja preko PUT /api/transakcije/{id}/ponavljanje.
     */
    @Transactional
    public TransakcijaDto izmeni(Long id, Long korisnikId, TransakcijaDto.Zahtev z) {
        Transakcija t = pronadjiMoju(id, korisnikId);
        if (t.jeTransfer()) {
            throw ApiException.losZahtev("Transfer se ne moze menjati - obrisite ga i napravite novi");
        }
        if (t.getNovcanik().isArhiviran()) {
            throw ApiException.losZahtev("Transakcija pripada arhiviranom novcaniku");
        }
        proveriPrihodIliTrosak(z.tip());
        Novcanik novcanik = aktivanNovcanik(z.novcanikId(), korisnikId);
        Kategorija kategorija = kategorijaZaTip(z.kategorijaId(), z.tip(), korisnikId);

        primeniEfekat(t, -1);
        t.setNaziv(z.naziv().trim());
        t.setIznos(Novac.zaokruzi(z.iznos()));
        t.setTip(z.tip());
        t.setKategorija(kategorija);
        t.setNovcanik(novcanik);
        if (z.datumTransakcije() != null) {
            t.setDatumTransakcije(z.datumTransakcije());
        }
        primeniEfekat(t, 1);
        return DtoMapper.transakcija(t);
    }

    @Transactional
    public void obrisi(Long id, Long korisnikId) {
        Transakcija t = pronadjiMoju(id, korisnikId);
        primeniEfekat(t, -1);
        transakcijaRepository.odvojiOdIzvorne(t.getId());
        transakcijaRepository.delete(t);
    }

    /** Ukljucivanje/iskljucivanje ponavljajuce transakcije (2.3). */
    @Transactional
    public TransakcijaDto postaviPonavljanje(Long id, Long korisnikId, TransakcijaDto.PonavljanjeZahtev z) {
        Transakcija t = pronadjiMoju(id, korisnikId);
        if (!t.isPonavljajuca()) {
            throw ApiException.losZahtev("Transakcija nije definisana kao ponavljajuca");
        }
        if (z.ucestalost() != null) {
            t.setUcestalost(z.ucestalost());
        }
        if (z.aktivno() && !t.isPonavljanjeAktivno()) {
            // pri ponovnom ukljucivanju ne generisemo propustene termine dok je bilo iskljuceno
            LocalDate danas = LocalDate.now();
            LocalDate sledece = t.getSledeceIzvrsavanje() != null
                    ? t.getSledeceIzvrsavanje() : t.getUcestalost().sledeci(t.getDatumTransakcije());
            while (sledece.isBefore(danas)) {
                sledece = t.getUcestalost().sledeci(sledece);
            }
            t.setSledeceIzvrsavanje(sledece);
        }
        t.setPonavljanjeAktivno(z.aktivno());
        generisiZaSablon(t, LocalDate.now());
        return DtoMapper.transakcija(t);
    }

    // ---------------- automatsko generisanje (2.3) ----------------

    /** Poziva ga scheduler: generise sve dospele ponavljajuce transakcije. */
    @Transactional
    public int generisiDospele(LocalDate danas) {
        int ukupno = 0;
        for (Transakcija sablon : transakcijaRepository
                .findByPonavljajucaTrueAndPonavljanjeAktivnoTrueAndSledeceIzvrsavanjeLessThanEqual(danas)) {
            ukupno += generisiZaSablon(sablon, danas);
        }
        return ukupno;
    }

    private int generisiZaSablon(Transakcija s, LocalDate danas) {
        if (!s.isPonavljajuca() || !s.isPonavljanjeAktivno() || s.getSledeceIzvrsavanje() == null
                || s.getNovcanik().isArhiviran()) {
            return 0;
        }
        if (s.jeTransfer() && (s.getCiljniNovcanik() == null || s.getCiljniNovcanik().isArhiviran())) {
            return 0;
        }
        int broj = 0;
        while (!s.getSledeceIzvrsavanje().isAfter(danas)) {
            Transakcija nova = new Transakcija();
            nova.setNaziv(s.getNaziv());
            nova.setIznos(s.getIznos());
            nova.setTip(s.getTip());
            nova.setKategorija(s.getKategorija());
            nova.setNovcanik(s.getNovcanik());
            nova.setCiljniNovcanik(s.getCiljniNovcanik());
            nova.setKorisnik(s.getKorisnik());
            nova.setDatumTransakcije(s.getSledeceIzvrsavanje());
            nova.setDatumKreiranja(LocalDateTime.now());
            nova.setIzvornaTransakcija(s);
            if (s.jeTransfer()) {
                // trenutni kurs u trenutku generisanja
                nova.setKonvertovaniIznos(Novac.konvertuj(s.getIznos(),
                        s.getNovcanik().getValuta(), s.getCiljniNovcanik().getValuta()));
            }
            primeniEfekat(nova, 1);
            transakcijaRepository.save(nova);
            s.setSledeceIzvrsavanje(s.getUcestalost().sledeci(s.getSledeceIzvrsavanje()));
            broj++;
        }
        return broj;
    }

    // ---------------- pomocne metode ----------------

    public Transakcija pronadjiMoju(Long id, Long korisnikId) {
        return transakcijaRepository.findByIdAndKorisnikId(id, korisnikId)
                .orElseThrow(() -> ApiException.nijePronadjeno("Transakcija ne postoji"));
    }

    /** znak = 1 primenjuje transakciju na stanje novcanika, znak = -1 ponistava je. */
    private void primeniEfekat(Transakcija t, int znak) {
        BigDecimal z = BigDecimal.valueOf(znak);
        switch (t.getTip()) {
            case PRIHOD -> t.getNovcanik().promeniStanje(t.getIznos().multiply(z));
            case TROSAK -> t.getNovcanik().promeniStanje(t.getIznos().multiply(z).negate());
            case TRANSFER -> {
                t.getNovcanik().promeniStanje(t.getIznos().multiply(z).negate());
                if (t.getCiljniNovcanik() != null) {
                    t.getCiljniNovcanik().promeniStanje(t.getKonvertovaniIznos().multiply(z));
                }
            }
        }
    }

    private void podesiPonavljanje(Transakcija t, boolean ponavljajuca, Ucestalost ucestalost) {
        if (ponavljajuca) {
            if (ucestalost == null) {
                throw ApiException.losZahtev("Za ponavljajucu transakciju mora se izabrati ucestalost");
            }
            t.setPonavljajuca(true);
            t.setUcestalost(ucestalost);
            t.setPonavljanjeAktivno(true);
            t.setSledeceIzvrsavanje(ucestalost.sledeci(t.getDatumTransakcije()));
        } else {
            t.setPonavljajuca(false);
            t.setUcestalost(null);
            t.setPonavljanjeAktivno(false);
            t.setSledeceIzvrsavanje(null);
        }
    }

    private Novcanik aktivanNovcanik(Long id, Long korisnikId) {
        Novcanik n = novcanikService.pronadjiMoj(id, korisnikId);
        if (n.isArhiviran()) {
            throw ApiException.losZahtev("Novcanik '" + n.getNaziv() + "' je arhiviran");
        }
        return n;
    }

    private Kategorija kategorijaZaTip(Long kategorijaId, Tip tip, Long korisnikId) {
        Kategorija k = kategorijaService.pronadjiMoju(kategorijaId, korisnikId);
        if (k.getTip() != tip) {
            throw ApiException.losZahtev("Kategorija '" + k.getNaziv() + "' je tipa " + k.getTip()
                    + ", a transakcija tipa " + tip);
        }
        return k;
    }

    private void proveriPrihodIliTrosak(Tip tip) {
        if (tip == Tip.TRANSFER) {
            throw ApiException.losZahtev("Za transfer koristite POST /api/transakcije/transfer");
        }
    }
}
