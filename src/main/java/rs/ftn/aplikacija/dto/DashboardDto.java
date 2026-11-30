package rs.ftn.aplikacija.dto;

import java.math.BigDecimal;
import java.util.List;

/** Admin dashboard (3.5). Novcani iznosi su preracunati u EUR. */
public record DashboardDto(
        long ukupnoKorisnika,
        long aktivnihKorisnika,
        BigDecimal prosecnoNovcaPoAktivnomKorisniku,
        BigDecimal ukupnoNovca,
        String valuta,
        List<StatistikaDto.TopTransakcija> top10Poslednjih30Dana,
        List<StatistikaDto.TopTransakcija> top10Poslednja2Minuta
) {
}
