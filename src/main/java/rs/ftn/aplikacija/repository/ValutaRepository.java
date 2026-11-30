package rs.ftn.aplikacija.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rs.ftn.aplikacija.entity.klase.Valuta;

import java.util.List;
import java.util.Optional;

public interface ValutaRepository extends JpaRepository<Valuta, Long> {

    Optional<Valuta> findByNazivIgnoreCase(String naziv);

    boolean existsByNazivIgnoreCase(String naziv);

    boolean existsByNazivIgnoreCaseAndIdNot(String naziv, Long id);

    List<Valuta> findAllByOrderByNazivAsc();
}
