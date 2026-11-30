package rs.ftn.aplikacija.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ftn.aplikacija.dto.BeleskaDto;
import rs.ftn.aplikacija.entity.klase.InterneBeleske;
import rs.ftn.aplikacija.exception.ApiException;
import rs.ftn.aplikacija.repository.InterneBeleskeRepository;
import rs.ftn.aplikacija.repository.KorisnikRepository;
import rs.ftn.aplikacija.util.DtoMapper;

import java.time.LocalDateTime;
import java.util.List;

/** Interne beleske o korisnicima - dostupne samo administratoru (3.1). */
@Service
@Transactional(readOnly = true)
public class InterneBeleskeService {

    private final InterneBeleskeRepository beleskeRepository;
    private final KorisnikService korisnikService;
    private final KorisnikRepository korisnikRepository;

    public InterneBeleskeService(InterneBeleskeRepository beleskeRepository, KorisnikService korisnikService,
                                 KorisnikRepository korisnikRepository) {
        this.beleskeRepository = beleskeRepository;
        this.korisnikService = korisnikService;
        this.korisnikRepository = korisnikRepository;
    }

    public List<BeleskaDto> zaKorisnika(Long korisnikId) {
        korisnikService.pronadji(korisnikId);
        return beleskeRepository.findByKorisnikIdOrderByDatumKreiranjaDesc(korisnikId).stream()
                .map(DtoMapper::beleska).toList();
    }

    @Transactional
    public BeleskaDto dodaj(Long korisnikId, Long adminId, BeleskaDto.Zahtev z) {
        InterneBeleske b = new InterneBeleske();
        b.setKorisnik(korisnikService.pronadji(korisnikId));
        b.setAutor(korisnikRepository.getReferenceById(adminId));
        b.setSadrzaj(z.sadrzaj().trim());
        b.setDatumKreiranja(LocalDateTime.now());
        return DtoMapper.beleska(beleskeRepository.save(b));
    }

    @Transactional
    public BeleskaDto izmeni(Long id, BeleskaDto.Zahtev z) {
        InterneBeleske b = pronadji(id);
        b.setSadrzaj(z.sadrzaj().trim());
        return DtoMapper.beleska(b);
    }

    @Transactional
    public void obrisi(Long id) {
        beleskeRepository.delete(pronadji(id));
    }

    private InterneBeleske pronadji(Long id) {
        return beleskeRepository.findById(id)
                .orElseThrow(() -> ApiException.nijePronadjeno("Beleska ne postoji"));
    }
}
