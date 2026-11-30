package rs.ftn.aplikacija.util;

import rs.ftn.aplikacija.entity.klase.Valuta;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Rad sa novcanim iznosima i konverzija valuta. Valuta.vrednost = koliko jedinica vredi 1 EUR. */
public final class Novac {

    private Novac() {
    }

    public static BigDecimal zaokruzi(BigDecimal iznos) {
        return iznos == null ? BigDecimal.ZERO : iznos.setScale(2, RoundingMode.HALF_UP);
    }

    /** Npr. 1 EUR -> RSD: 1 / 1 * 117.2 = 117.20 RSD. */
    public static BigDecimal konvertuj(BigDecimal iznos, Valuta iz, Valuta u) {
        if (iznos == null) {
            return BigDecimal.ZERO;
        }
        if (iz == null || u == null || iz.getId().equals(u.getId())) {
            return zaokruzi(iznos);
        }
        return iznos.divide(iz.getVrednost(), 10, RoundingMode.HALF_UP)
                .multiply(u.getVrednost())
                .setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal uEur(BigDecimal iznos, Valuta iz) {
        if (iznos == null) {
            return BigDecimal.ZERO;
        }
        return iznos.divide(iz.getVrednost(), 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal procenat(BigDecimal deo, BigDecimal celina) {
        if (celina == null || celina.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return deo.multiply(BigDecimal.valueOf(100)).divide(celina, 2, RoundingMode.HALF_UP);
    }
}
