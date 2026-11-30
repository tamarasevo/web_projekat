package rs.ftn.aplikacija.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import rs.ftn.aplikacija.entity.klase.Korisnik;
import rs.ftn.aplikacija.entity.klase.enums.Uloga;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface KorisnikRepository extends JpaRepository<Korisnik, Long> {

    Optional<Korisnik> findByKorisnickoImeIgnoreCase(String korisnickoIme);

    Optional<Korisnik> findByMejlIgnoreCase(String mejl);

    boolean existsByKorisnickoImeIgnoreCase(String korisnickoIme);

    boolean existsByMejlIgnoreCase(String mejl);

    boolean existsByKorisnickoImeIgnoreCaseAndIdNot(String korisnickoIme, Long id);

    boolean existsByMejlIgnoreCaseAndIdNot(String mejl, Long id);

    boolean existsByValutaId(Long valutaId);

    long countByUloga(Uloga uloga);

    List<Korisnik> findByUlogaAndPoslednjaAktivnostAfter(Uloga uloga, LocalDateTime posle);

    List<Korisnik> findAllByOrderByIdAsc();

    @Transactional
    @Modifying
    @Query("update Korisnik k set k.poslednjaAktivnost = :vreme where k.id = :id")
    void azurirajAktivnost(@Param("id") Long id, @Param("vreme") LocalDateTime vreme);
}
