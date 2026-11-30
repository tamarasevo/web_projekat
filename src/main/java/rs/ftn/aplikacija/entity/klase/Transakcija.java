package rs.ftn.aplikacija.entity.klase;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import rs.ftn.aplikacija.entity.klase.enums.Tip;
import rs.ftn.aplikacija.entity.klase.enums.Ucestalost;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Transakcija {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String naziv;

    /** Uvek pozitivan iznos u valuti novcanika; smer odredjuje tip. */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal iznos;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tip tip;

    @Column(nullable = false)
    private LocalDate datumTransakcije;

    /** Tacan trenutak unosa (za "top 10 transakcija u poslednja 2 minuta"). */
    @Column(nullable = false)
    private LocalDateTime datumKreiranja;

    // --- ponavljanje ---
    private boolean ponavljajuca;

    @Enumerated(EnumType.STRING)
    private Ucestalost ucestalost;

    /** Ponavljanje se moze iskljuciti bez brisanja transakcije. */
    private boolean ponavljanjeAktivno;

    private LocalDate sledeceIzvrsavanje;

    /** Za automatski generisane transakcije: ponavljajuca transakcija iz koje su nastale. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Transakcija izvornaTransakcija;

    // --- veze ---
    /** Null kod transfera. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Kategorija kategorija;

    /** Kod transfera: novcanik SA kog se prebacuje. */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Novcanik novcanik;

    /** Samo kod transfera: novcanik NA koji se prebacuje. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Novcanik ciljniNovcanik;

    /** Samo kod transfera: iznos preracunat u valutu ciljnog novcanika. */
    @Column(precision = 19, scale = 2)
    private BigDecimal konvertovaniIznos;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Korisnik korisnik;

    public boolean jeTransfer() {
        return tip == Tip.TRANSFER;
    }
}
