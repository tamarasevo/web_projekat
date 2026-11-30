package rs.ftn.aplikacija.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.ftn.aplikacija.dto.NovcanikDto;
import rs.ftn.aplikacija.entity.klase.Korisnik;
import rs.ftn.aplikacija.entity.klase.Novcanik;
import rs.ftn.aplikacija.entity.klase.Valuta;
import rs.ftn.aplikacija.exception.ApiException;
import rs.ftn.aplikacija.repository.GoalRepository;
import rs.ftn.aplikacija.repository.KorisnikRepository;
import rs.ftn.aplikacija.repository.NovcanikRepository;
import rs.ftn.aplikacija.repository.TransakcijaRepository;
import rs.ftn.aplikacija.util.DtoMapper;
import rs.ftn.aplikacija.util.Novac;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class NovcanikService {

    private final NovcanikRepository novcanikRepository;
    private final TransakcijaRepository transakcijaRepository;
    private final GoalRepository goalRepository;
    private final KorisnikRepository korisnikRepository;
    private final ValutaService valutaService;

    public NovcanikService(NovcanikRepository novcanikRepository, TransakcijaRepository transakcijaRepository,
                           GoalRepository goalRepository, KorisnikRepository korisnikRepository,
                           ValutaService valutaService) {
        this.novcanikRepository = novcanikRepository;
        this.transakcijaRepository = transakcijaRepository;
        this.goalRepository = goalRepository;
        this.korisnikRepository = korisnikRepository;
        this.valutaService = valutaService;
    }

    /** arhiviran == null -> svi novcanici. */
    public List<NovcanikDto> lista(Long korisnikId, Boolean arhiviran) {
        List<Novcanik> lista = arhiviran == null
                ? novcanikRepository.findByKorisnikIdOrderByIdAsc(korisnikId)
                : novcanikRepository.findByKorisnikIdAndArhiviranOrderByIdAsc(korisnikId, arhiviran);
        return lista.stream().map(DtoMapper::novcanik).toList();
    }

    public NovcanikDto jedan(Long id, Long korisnikId) {
        return DtoMapper.novcanik(pronadjiMoj(id, korisnikId));
    }

    /** Korisnik moze pristupiti samo svojim novcanicima. */
    public Novcanik pronadjiMoj(Long id, Long korisnikId) {
        return novcanikRepository.findByIdAndKorisnikId(id, korisnikId)
                .orElseThrow(() -> ApiException.nijePronadjeno("Novcanik ne postoji"));
    }

    @Transactional
    public NovcanikDto kreiraj(Long korisnikId, NovcanikDto.Zahtev z) {
        return DtoMapper.novcanik(kreirajEntitet(korisnikId, z, z.stedni()));
    }

    @Transactional
    public Novcanik kreirajEntitet(Long korisnikId, NovcanikDto.Zahtev z, boolean stedni) {
        BigDecimal pocetno = Novac.zaokruzi(z.pocetnoStanje() != null ? z.pocetnoStanje() : BigDecimal.ZERO);
        Novcanik n = new Novcanik();
        n.setNaziv(z.naziv().trim());
        n.setPocetnoStanje(pocetno);
        n.setTrenutnoStanje(pocetno);
        n.setValuta(valutaService.pronadji(z.valutaId()));
        n.setDatumKreiranja(LocalDate.now());
        n.setStedni(stedni);
        n.setKorisnik(korisnikRepository.getReferenceById(korisnikId));
        return novcanikRepository.save(n);
    }

    /** Promena pocetnog stanja pomera i trenutno stanje za istu razliku. */
    @Transactional
    public NovcanikDto izmeni(Long id, Long korisnikId, NovcanikDto.Zahtev z) {
        Novcanik n = pronadjiMoj(id, korisnikId);
        if (!n.getValuta().getId().equals(z.valutaId())) {
            if (transakcijaRepository.existsByNovcanikIdOrCiljniNovcanikId(id, id)) {
                throw ApiException.losZahtev("Valuta se ne moze promeniti jer novcanik ima transakcije");
            }
            n.setValuta(valutaService.pronadji(z.valutaId()));
        }
        if (!z.stedni() && n.isStedni() && goalRepository.existsByNovcanikId(id)) {
            throw ApiException.losZahtev("Novcanik ima cilj stednje pa mora ostati stedni");
        }
        BigDecimal novoPocetno = Novac.zaokruzi(z.pocetnoStanje() != null ? z.pocetnoStanje() : n.getPocetnoStanje());
        n.promeniStanje(novoPocetno.subtract(n.getPocetnoStanje()));
        n.setPocetnoStanje(novoPocetno);
        n.setNaziv(z.naziv().trim());
        n.setStedni(z.stedni());
        return DtoMapper.novcanik(n);
    }

    /**
     * Brise novcanik, njegove transakcije i cilj stednje. Transferi koji su DOSLI sa drugih
     * novcanika ostaju kod tih novcanika (samo gube vezu ka obrisanom novcaniku).
     */
    @Transactional
    public void obrisi(Long id, Long korisnikId) {
        Novcanik n = pronadjiMoj(id, korisnikId);
        goalRepository.deleteByNovcanikId(id);
        transakcijaRepository.odvojiCiljniNovcanik(id);
        transakcijaRepository.odvojiIzvorneUNovcaniku(id);
        transakcijaRepository.obrisiZaNovcanik(id);
        novcanikRepository.delete(n);
    }

    /** Arhivirani novcanik ne prima nove transakcije i ne racuna se u ukupno stanje. */
    @Transactional
    public NovcanikDto postaviArhiviran(Long id, Long korisnikId, boolean arhiviran) {
        Novcanik n = pronadjiMoj(id, korisnikId);
        n.setArhiviran(arhiviran);
        return DtoMapper.novcanik(n);
    }

    /** Ukupno i pojedinacno stanje aktivnih novcanika, preracunato u valutu korisnika (2.1). */
    public NovcanikDto.Stanje stanje(Long korisnikId) {
        Korisnik korisnik = korisnikRepository.findById(korisnikId)
                .orElseThrow(() -> ApiException.nijePronadjeno("Korisnik ne postoji"));
        Valuta cilj = valutaService.valutaZaPrikaz(korisnik);

        List<NovcanikDto.StavkaStanja> stavke = novcanikRepository
                .findByKorisnikIdAndArhiviranOrderByIdAsc(korisnikId, false).stream()
                .map(n -> new NovcanikDto.StavkaStanja(n.getId(), n.getNaziv(), n.getValuta().getNaziv(),
                        n.getTrenutnoStanje(), Novac.konvertuj(n.getTrenutnoStanje(), n.getValuta(), cilj), n.isStedni()))
                .toList();
        BigDecimal ukupno = stavke.stream().map(NovcanikDto.StavkaStanja::uValutiKorisnika)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ukupnoStedni = stavke.stream().filter(NovcanikDto.StavkaStanja::stedni)
                .map(NovcanikDto.StavkaStanja::uValutiKorisnika).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new NovcanikDto.Stanje(cilj != null ? cilj.getNaziv() : null, ukupno, ukupnoStedni, stavke);
    }
}
