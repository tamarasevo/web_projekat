package rs.ftn.aplikacija.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import rs.ftn.aplikacija.entity.klase.enums.Tip;
import rs.ftn.aplikacija.entity.klase.enums.Ucestalost;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record TransakcijaDto(
        Long id,
        String naziv,
        BigDecimal iznos,
        Tip tip,
        LocalDate datumTransakcije,
        LocalDateTime datumKreiranja,
        Long kategorijaId,
        String kategorija,
        Long novcanikId,
        String novcanik,
        String valuta,
        // samo kod transfera
        Long ciljniNovcanikId,
        String ciljniNovcanik,
        BigDecimal konvertovaniIznos,
        String ciljnaValuta,
        // ponavljanje
        boolean ponavljajuca,
        Ucestalost ucestalost,
        boolean ponavljanjeAktivno,
        LocalDate sledeceIzvrsavanje,
        Long izvornaTransakcijaId,
        // vlasnik (korisno adminu)
        Long korisnikId,
        String korisnickoIme
) {

    /** Prihod ili trosak. Ako je ponavljajuca = true, ucestalost je obavezna. */
    public record Zahtev(
            @NotBlank(message = "Naziv je obavezan") String naziv,
            @NotNull(message = "Iznos je obavezan") @Positive(message = "Iznos mora biti veci od 0") BigDecimal iznos,
            @NotNull(message = "Tip je obavezan (PRIHOD ili TROSAK)") Tip tip,
            @NotNull(message = "Kategorija je obavezna") Long kategorijaId,
            @NotNull(message = "Novcanik je obavezan") Long novcanikId,
            /** Ako nije zadat, koristi se danasnji datum. */
            LocalDate datumTransakcije,
            boolean ponavljajuca,
            Ucestalost ucestalost
    ) {
    }

    /** Prebacivanje sredstava; iznos je u valuti izvornog novcanika, konverzija se racuna automatski. */
    public record TransferZahtev(
            String naziv,
            @NotNull(message = "Iznos je obavezan") @Positive(message = "Iznos mora biti veci od 0") BigDecimal iznos,
            @NotNull(message = "Izvorni novcanik je obavezan") Long izNovcanikId,
            @NotNull(message = "Ciljni novcanik je obavezan") Long uNovcanikId,
            LocalDate datumTransakcije,
            boolean ponavljajuca,
            Ucestalost ucestalost
    ) {
    }

    /** Ukljucivanje/iskljucivanje ponavljanja i (opciono) promena ucestalosti. */
    public record PonavljanjeZahtev(
            @NotNull(message = "Polje 'aktivno' je obavezno") Boolean aktivno,
            Ucestalost ucestalost
    ) {
    }
}
