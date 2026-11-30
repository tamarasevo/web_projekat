package rs.ftn.aplikacija.entity.klase;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Novcanik {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String naziv;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal pocetnoStanje = BigDecimal.ZERO;

    /** Azurira se nakon svake transakcije. */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal trenutnoStanje = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDate datumKreiranja;

    private boolean stedni;
    private boolean arhiviran;

    @ManyToOne(optional = false)
    private Valuta valuta;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Korisnik korisnik;

    @OneToMany(mappedBy = "novcanik")
    private Set<Transakcija> transakcije = new HashSet<>();

    /** Dolazni transferi sa drugih novcanika. */
    @OneToMany(mappedBy = "ciljniNovcanik")
    private Set<Transakcija> dolazniTransferi = new HashSet<>();

    public void promeniStanje(BigDecimal promena) {
        this.trenutnoStanje = this.trenutnoStanje.add(promena);
    }
}
