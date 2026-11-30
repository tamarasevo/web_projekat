package rs.ftn.aplikacija.entity.klase;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import rs.ftn.aplikacija.entity.klase.enums.Tip;

import java.util.HashSet;
import java.util.Set;

/**
 * korisnik == null  -> globalni sablon koji odrzava administrator; kopira se svakom NOVOM korisniku
 *                      (samo ako je aktivna).
 * korisnik != null  -> kategorija pripada korisniku. predefinisan = true znaci da je nastala
 *                      kopiranjem sablona, pa njene izmene vidi samo taj korisnik.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
public class Kategorija {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String naziv;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tip tip;                // PRIHOD ili TROSAK

    private boolean predefinisan;

    /** Samo za globalne sablone: neaktivne novi korisnici ne dobijaju. */
    private boolean aktivna = true;

    @ManyToOne(fetch = FetchType.LAZY)
    private Korisnik korisnik;

    @OneToMany(mappedBy = "kategorija")
    private Set<Transakcija> transakcije = new HashSet<>();

    public Kategorija(String naziv, Tip tip, boolean predefinisan, Korisnik korisnik) {
        this.naziv = naziv;
        this.tip = tip;
        this.predefinisan = predefinisan;
        this.korisnik = korisnik;
    }
}
