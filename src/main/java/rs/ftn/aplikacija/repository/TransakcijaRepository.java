package rs.ftn.aplikacija.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import rs.ftn.aplikacija.entity.klase.Transakcija;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Filtriranje, sortiranje i paginacija idu preko JpaSpecificationExecutor (vidi TransakcijaSpecifikacije). */
public interface TransakcijaRepository extends JpaRepository<Transakcija, Long>, JpaSpecificationExecutor<Transakcija> {

    Optional<Transakcija> findByIdAndKorisnikId(Long id, Long korisnikId);

    /** Ponavljajuce transakcije kojima je doslo vreme za generisanje. */
    List<Transakcija> findByPonavljajucaTrueAndPonavljanjeAktivnoTrueAndSledeceIzvrsavanjeLessThanEqual(LocalDate datum);

    List<Transakcija> findByKorisnikIdAndPonavljajucaTrueOrderByDatumTransakcijeDesc(Long korisnikId);

    boolean existsByKategorijaId(Long kategorijaId);

    boolean existsByNovcanikIdOrCiljniNovcanikId(Long novcanikId, Long ciljniNovcanikId);

    /** Sve transakcije koje uticu na stanje novcanika (ukljucujuci dolazne transfere), hronoloski. */
    @Query("select t from Transakcija t where t.novcanik.id = :id or t.ciljniNovcanik.id = :id " +
            "order by t.datumTransakcije asc, t.datumKreiranja asc, t.id asc")
    List<Transakcija> sveZaNovcanik(@Param("id") Long novcanikId);

    List<Transakcija> findByDatumTransakcijeBetween(LocalDate od, LocalDate doDatuma);

    List<Transakcija> findByDatumKreiranjaGreaterThanEqual(LocalDateTime od);

    // --- pomocni upiti za brisanje ---
    @Modifying(flushAutomatically = true)
    @Query("update Transakcija t set t.izvornaTransakcija = null where t.izvornaTransakcija.id = :id")
    void odvojiOdIzvorne(@Param("id") Long izvornaId);

    @Modifying(flushAutomatically = true)
    @Query("update Transakcija t set t.izvornaTransakcija = null where t.novcanik.id = :id")
    void odvojiIzvorneUNovcaniku(@Param("id") Long novcanikId);

    @Modifying(flushAutomatically = true)
    @Query("update Transakcija t set t.ciljniNovcanik = null where t.ciljniNovcanik.id = :id")
    void odvojiCiljniNovcanik(@Param("id") Long novcanikId);

    @Modifying(flushAutomatically = true)
    @Query("delete from Transakcija t where t.novcanik.id = :id")
    void obrisiZaNovcanik(@Param("id") Long novcanikId);
}
