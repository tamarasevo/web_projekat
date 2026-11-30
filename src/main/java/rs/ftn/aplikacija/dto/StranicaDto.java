package rs.ftn.aplikacija.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/** Jedna stranica rezultata (paginacija). */
public record StranicaDto<T>(
        List<T> sadrzaj,
        int stranica,
        int velicina,
        long ukupnoElemenata,
        int ukupnoStranica
) {
    public static <T> StranicaDto<T> od(Page<T> page) {
        return new StranicaDto<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
