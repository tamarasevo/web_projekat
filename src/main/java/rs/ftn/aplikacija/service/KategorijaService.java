package rs.ftn.aplikacija.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ftn.aplikacija.dto.KategorijaDto;
import rs.ftn.aplikacija.entity.klase.Kategorija;
import rs.ftn.aplikacija.entity.klase.Korisnik;
import rs.ftn.aplikacija.entity.klase.enums.Tip;
import rs.ftn.aplikacija.exception.ApiException;
import rs.ftn.aplikacija.repository.KategorijaRepository;
import rs.ftn.aplikacija.repository.KorisnikRepository;
import rs.ftn.aplikacija.repository.TransakcijaRepository;
import rs.ftn.aplikacija.util.DtoMapper;

import java.util.List;

/**
 * Globalne (predefinisane) kategorije su sabloni bez korisnika. Pri registraciji se svakom
 * korisniku prave KOPIJE aktivnih sablona - zato korisnik moze da ih menja, a da to
 * ne vide drugi korisnici (2.4), i zato brisanje sablona ne dira postojece korisnike (3.2).
 */
@Service
@Transactional(readOnly = true)
public class KategorijaService {

    private final KategorijaRepository kategorijaRepository;
    private final KorisnikRepository korisnikRepository;
    private final TransakcijaRepository transakcijaRepository;

    public KategorijaService(KategorijaRepository kategorijaRepository, KorisnikRepository korisnikRepository,
                             TransakcijaRepository transakcijaRepository) {
        this.kategorijaRepository = kategorijaRepository;
        this.korisnikRepository = korisnikRepository;
        this.transakcijaRepository = transakcijaRepository;
    }

    // ---------------- korisnik (2.4) ----------------

    public List<KategorijaDto> mojeKategorije(Long korisnikId, Tip tip) {
        List<Kategorija> lista = tip == null
                ? kategorijaRepository.findByKorisnikIdOrderByTipAscNazivAsc(korisnikId)
                : kategorijaRepository.findByKorisnikIdAndTipOrderByNazivAsc(korisnikId, tip);
        return lista.stream().map(DtoMapper::kategorija).toList();
    }

    public Kategorija pronadjiMoju(Long id, Long korisnikId) {
        return kategorijaRepository.findByIdAndKorisnikId(id, korisnikId)
                .orElseThrow(() -> ApiException.nijePronadjeno("Kategorija ne postoji"));
    }

    @Transactional
    public KategorijaDto kreiraj(Long korisnikId, KategorijaDto.Zahtev z) {
        proveriTip(z.tip());
        String naziv = z.naziv().trim();
        if (kategorijaRepository.existsByKorisnikIdAndNazivIgnoreCaseAndTip(korisnikId, naziv, z.tip())) {
            throw ApiException.konflikt("Vec imate kategoriju '" + naziv + "'");
        }
        Kategorija k = new Kategorija(naziv, z.tip(), false, korisnikRepository.getReferenceById(korisnikId));
        return DtoMapper.kategorija(kategorijaRepository.save(k));
    }

    @Transactional
    public KategorijaDto izmeni(Long id, Long korisnikId, KategorijaDto.Zahtev z) {
        Kategorija k = pronadjiMoju(id, korisnikId);
        proveriTip(z.tip());
        String naziv = z.naziv().trim();
        if (k.getTip() != z.tip() && transakcijaRepository.existsByKategorijaId(id)) {
            throw ApiException.losZahtev("Tip kategorije se ne moze promeniti jer postoje transakcije u njoj");
        }
        if (kategorijaRepository.existsByKorisnikIdAndNazivIgnoreCaseAndTipAndIdNot(korisnikId, naziv, z.tip(), id)) {
            throw ApiException.konflikt("Vec imate kategoriju '" + naziv + "'");
        }
        k.setNaziv(naziv);
        k.setTip(z.tip());
        return DtoMapper.kategorija(k);
    }

    @Transactional
    public void obrisi(Long id, Long korisnikId) {
        Kategorija k = pronadjiMoju(id, korisnikId);
        if (transakcijaRepository.existsByKategorijaId(id)) {
            throw ApiException.konflikt("Kategorija se koristi u transakcijama i ne moze se obrisati");
        }
        kategorijaRepository.delete(k);
    }

    /** Poziva se pri registraciji: korisnik dobija kopije svih aktivnih predefinisanih kategorija. */
    @Transactional
    public void dodeliPredefinisane(Korisnik korisnik) {
        List<Kategorija> kopije = kategorijaRepository.findByKorisnikIsNullAndAktivnaTrue().stream()
                .map(g -> new Kategorija(g.getNaziv(), g.getTip(), true, korisnik))
                .toList();
        kategorijaRepository.saveAll(kopije);
    }

    // ---------------- administrator (3.2) ----------------

    public List<KategorijaDto> globalne() {
        return kategorijaRepository.findByKorisnikIsNullOrderByTipAscNazivAsc().stream()
                .map(DtoMapper::kategorija).toList();
    }

    @Transactional
    public KategorijaDto kreirajGlobalnu(KategorijaDto.Zahtev z) {
        proveriTip(z.tip());
        String naziv = z.naziv().trim();
        if (kategorijaRepository.existsByKorisnikIsNullAndNazivIgnoreCaseAndTip(naziv, z.tip())) {
            throw ApiException.konflikt("Predefinisana kategorija '" + naziv + "' vec postoji");
        }
        return DtoMapper.kategorija(kategorijaRepository.save(new Kategorija(naziv, z.tip(), true, null)));
    }

    @Transactional
    public KategorijaDto izmeniGlobalnu(Long id, KategorijaDto.Zahtev z) {
        Kategorija k = pronadjiGlobalnu(id);
        proveriTip(z.tip());
        String naziv = z.naziv().trim();
        if (kategorijaRepository.existsByKorisnikIsNullAndNazivIgnoreCaseAndTipAndIdNot(naziv, z.tip(), id)) {
            throw ApiException.konflikt("Predefinisana kategorija '" + naziv + "' vec postoji");
        }
        k.setNaziv(naziv);
        k.setTip(z.tip());
        return DtoMapper.kategorija(k);
    }

    @Transactional
    public KategorijaDto postaviAktivnost(Long id, boolean aktivna) {
        Kategorija k = pronadjiGlobalnu(id);
        k.setAktivna(aktivna);
        return DtoMapper.kategorija(k);
    }

    /** Postojeci korisnici zadrzavaju svoju kopiju; samo novi korisnici je vise nece dobiti. */
    @Transactional
    public void obrisiGlobalnu(Long id) {
        kategorijaRepository.delete(pronadjiGlobalnu(id));
    }

    private Kategorija pronadjiGlobalnu(Long id) {
        return kategorijaRepository.findByIdAndKorisnikIsNull(id)
                .orElseThrow(() -> ApiException.nijePronadjeno("Predefinisana kategorija ne postoji"));
    }

    private void proveriTip(Tip tip) {
        if (tip == Tip.TRANSFER) {
            throw ApiException.losZahtev("Kategorija moze biti samo PRIHOD ili TROSAK");
        }
    }
}
