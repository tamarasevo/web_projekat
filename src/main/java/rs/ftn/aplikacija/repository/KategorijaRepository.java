package rs.ftn.aplikacija.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rs.ftn.aplikacija.entity.klase.Kategorija;
import rs.ftn.aplikacija.entity.klase.enums.Tip;

import java.util.List;
import java.util.Optional;

public interface KategorijaRepository extends JpaRepository<Kategorija, Long> {

    // --- globalni sabloni (korisnik == null) ---
    List<Kategorija> findByKorisnikIsNullOrderByTipAscNazivAsc();

    List<Kategorija> findByKorisnikIsNullAndAktivnaTrue();

    Optional<Kategorija> findByIdAndKorisnikIsNull(Long id);

    boolean existsByKorisnikIsNullAndNazivIgnoreCaseAndTip(String naziv, Tip tip);

    boolean existsByKorisnikIsNullAndNazivIgnoreCaseAndTipAndIdNot(String naziv, Tip tip, Long id);

    long countByKorisnikIsNull();

    // --- kategorije korisnika ---
    List<Kategorija> findByKorisnikIdOrderByTipAscNazivAsc(Long korisnikId);

    List<Kategorija> findByKorisnikIdAndTipOrderByNazivAsc(Long korisnikId, Tip tip);

    Optional<Kategorija> findByIdAndKorisnikId(Long id, Long korisnikId);

    boolean existsByKorisnikIdAndNazivIgnoreCaseAndTip(Long korisnikId, String naziv, Tip tip);

    boolean existsByKorisnikIdAndNazivIgnoreCaseAndTipAndIdNot(Long korisnikId, String naziv, Tip tip, Long id);
}
