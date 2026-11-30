package rs.ftn.aplikacija.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rs.ftn.aplikacija.entity.klase.Goal;

import java.util.List;
import java.util.Optional;

public interface GoalRepository extends JpaRepository<Goal, Long> {

    List<Goal> findByKorisnikIdOrderByRokAsc(Long korisnikId);

    Optional<Goal> findByIdAndKorisnikId(Long id, Long korisnikId);

    /** Jedan cilj po novcaniku. */
    boolean existsByNovcanikId(Long novcanikId);

    void deleteByNovcanikId(Long novcanikId);
}
