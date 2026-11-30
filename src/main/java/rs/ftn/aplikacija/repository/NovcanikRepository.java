package rs.ftn.aplikacija.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rs.ftn.aplikacija.entity.klase.Novcanik;

import java.util.List;
import java.util.Optional;

public interface NovcanikRepository extends JpaRepository<Novcanik, Long> {

    List<Novcanik> findByKorisnikIdOrderByIdAsc(Long korisnikId);

    List<Novcanik> findByKorisnikIdAndArhiviranOrderByIdAsc(Long korisnikId, boolean arhiviran);

    Optional<Novcanik> findByIdAndKorisnikId(Long id, Long korisnikId);

    boolean existsByValutaId(Long valutaId);
}
