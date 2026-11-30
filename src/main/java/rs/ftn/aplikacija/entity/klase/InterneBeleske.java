package rs.ftn.aplikacija.entity.klase;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Interna beleska administratora o korisniku (vidljiva samo administratoru). */
@Getter
@Setter
@NoArgsConstructor
@Entity
public class InterneBeleske {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2000)
    private String sadrzaj;

    @Column(nullable = false)
    private LocalDateTime datumKreiranja;

    /** Korisnik na kog se beleska odnosi. */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Korisnik korisnik;

    /** Administrator koji je napisao belesku. */
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Korisnik autor;
}
