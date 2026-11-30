package rs.ftn.aplikacija.entity.klase;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cilj stednje. Jedan cilj po stednom novcaniku - trenutno sakupljen iznos
 * je uvek trenutno stanje tog novcanika (nema dupliranja stanja).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
public class Goal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String naziv;

    /** Zeljeni iznos u valuti stednog novcanika. */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal ciljniIznos;

    @Column(nullable = false)
    private LocalDate rok;

    @Column(nullable = false)
    private LocalDate datumKreiranja;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(unique = true)
    private Novcanik novcanik;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Korisnik korisnik;
}
