package rs.ftn.aplikacija.entity.klase;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import rs.ftn.aplikacija.entity.klase.enums.Uloga;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Korisnik {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ime;

    @Column(nullable = false)
    private String prezime;

    @Column(nullable = false, unique = true)
    private String korisnickoIme;

    @Column(nullable = false, unique = true)
    private String mejl;

    @Column(nullable = false)
    private String lozinkaHash;     // BCrypt hes

    private LocalDate datumRodjenja;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Uloga uloga = Uloga.KORISNIK;

    private String profilnaSlika;   // putanja do slike

    /** Podrazumevana valuta - u njoj se prikazuju ukupno stanje i statistika. */
    @ManyToOne
    private Valuta valuta;

    @Column(nullable = false)
    private LocalDate datumRegistracije;

    /** Koristi se za broj aktivnih korisnika na admin dashboardu. */
    private LocalDateTime poslednjaAktivnost;

    private boolean blokiran;

    @OneToMany(mappedBy = "korisnik")
    private Set<Novcanik> novcanici = new HashSet<>();

    @OneToMany(mappedBy = "korisnik")
    private Set<Transakcija> transakcije = new HashSet<>();

    @OneToMany(mappedBy = "korisnik")
    private Set<Kategorija> kategorije = new HashSet<>();

    @OneToMany(mappedBy = "korisnik")
    private Set<Goal> ciljevi = new HashSet<>();
}
