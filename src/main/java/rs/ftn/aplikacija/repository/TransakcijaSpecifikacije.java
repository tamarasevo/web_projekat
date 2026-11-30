package rs.ftn.aplikacija.repository;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import rs.ftn.aplikacija.dto.TransakcijaFilter;
import rs.ftn.aplikacija.entity.klase.Kategorija;
import rs.ftn.aplikacija.entity.klase.Transakcija;

import java.util.ArrayList;
import java.util.List;

/** Dinamicko filtriranje transakcija - svaki filter se primenjuje samo ako je zadat. */
public final class TransakcijaSpecifikacije {

    private TransakcijaSpecifikacije() {
    }

    public static Specification<Transakcija> filter(TransakcijaFilter f) {
        return (root, query, cb) -> {
            List<Predicate> uslovi = new ArrayList<>();

            if (f.getKorisnikId() != null) {
                uslovi.add(cb.equal(root.get("korisnik").get("id"), f.getKorisnikId()));
            }
            if (f.getNovcanikId() != null) {
                // ukljucujemo i dolazne transfere na taj novcanik
                Join<Object, Object> ciljni = root.join("ciljniNovcanik", JoinType.LEFT);
                uslovi.add(cb.or(
                        cb.equal(root.get("novcanik").get("id"), f.getNovcanikId()),
                        cb.equal(ciljni.get("id"), f.getNovcanikId())));
            }
            if (f.getKategorijaId() != null || hasText(f.getKategorijaNaziv())) {
                Join<Transakcija, Kategorija> kat = root.join("kategorija", JoinType.LEFT);
                if (f.getKategorijaId() != null) {
                    uslovi.add(cb.equal(kat.get("id"), f.getKategorijaId()));
                }
                if (hasText(f.getKategorijaNaziv())) {
                    uslovi.add(cb.like(cb.lower(kat.get("naziv")),
                            "%" + f.getKategorijaNaziv().trim().toLowerCase() + "%"));
                }
            }
            if (f.getTip() != null) {
                uslovi.add(cb.equal(root.get("tip"), f.getTip()));
            }
            if (f.getDatumOd() != null) {
                uslovi.add(cb.greaterThanOrEqualTo(root.get("datumTransakcije"), f.getDatumOd()));
            }
            if (f.getDatumDo() != null) {
                uslovi.add(cb.lessThanOrEqualTo(root.get("datumTransakcije"), f.getDatumDo()));
            }
            if (f.getMinIznos() != null) {
                uslovi.add(cb.greaterThanOrEqualTo(root.get("iznos"), f.getMinIznos()));
            }
            if (f.getMaxIznos() != null) {
                uslovi.add(cb.lessThanOrEqualTo(root.get("iznos"), f.getMaxIznos()));
            }
            if (f.getPonavljajuca() != null) {
                uslovi.add(cb.equal(root.get("ponavljajuca"), f.getPonavljajuca()));
            }
            if (hasText(f.getPretraga())) {
                uslovi.add(cb.like(cb.lower(root.get("naziv")), "%" + f.getPretraga().trim().toLowerCase() + "%"));
            }
            return cb.and(uslovi.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
