package rs.ftn.aplikacija.entity.klase;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Entity
public class Valuta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String naziv;           // RSD, EUR, USD...

    /** Koliko jedinica ove valute vredi 1 EUR (EUR = 1, RSD = 117.2, USD = 1.08...). */
    @Column(nullable = false, precision = 19, scale = 6)
    private BigDecimal vrednost;

    @OneToMany(mappedBy = "valuta")
    private Set<Novcanik> novcanici = new HashSet<>();

    public Valuta(String naziv, BigDecimal vrednost) {
        this.naziv = naziv;
        this.vrednost = vrednost;
    }
}
