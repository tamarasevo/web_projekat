package rs.ftn.aplikacija.util;

import rs.ftn.aplikacija.dto.*;
import rs.ftn.aplikacija.entity.klase.*;

/** Pretvaranje entiteta u DTO (entiteti se nikad ne vracaju direktno kao JSON). */
public final class DtoMapper {

    private DtoMapper() {
    }

    public static KorisnikDto korisnik(Korisnik k) {
        Valuta v = k.getValuta();
        return new KorisnikDto(k.getId(), k.getIme(), k.getPrezime(), k.getKorisnickoIme(), k.getMejl(),
                k.getDatumRodjenja(), k.getUloga(), k.getProfilnaSlika(),
                v != null ? v.getId() : null, v != null ? v.getNaziv() : null,
                k.getDatumRegistracije(), k.getPoslednjaAktivnost(), k.isBlokiran());
    }

    public static ValutaDto valuta(Valuta v) {
        return new ValutaDto(v.getId(), v.getNaziv(), v.getVrednost());
    }

    public static NovcanikDto novcanik(Novcanik n) {
        return new NovcanikDto(n.getId(), n.getNaziv(), n.getPocetnoStanje(), n.getTrenutnoStanje(),
                n.getValuta().getId(), n.getValuta().getNaziv(), n.getDatumKreiranja(),
                n.isStedni(), n.isArhiviran());
    }

    public static KategorijaDto kategorija(Kategorija k) {
        return new KategorijaDto(k.getId(), k.getNaziv(), k.getTip(), k.isPredefinisan(), k.isAktivna());
    }

    public static TransakcijaDto transakcija(Transakcija t) {
        Kategorija k = t.getKategorija();
        Novcanik n = t.getNovcanik();
        Novcanik c = t.getCiljniNovcanik();
        Transakcija izvorna = t.getIzvornaTransakcija();
        return new TransakcijaDto(
                t.getId(), t.getNaziv(), t.getIznos(), t.getTip(), t.getDatumTransakcije(), t.getDatumKreiranja(),
                k != null ? k.getId() : null, k != null ? k.getNaziv() : null,
                n.getId(), n.getNaziv(), n.getValuta().getNaziv(),
                c != null ? c.getId() : null, c != null ? c.getNaziv() : null,
                t.getKonvertovaniIznos(), c != null ? c.getValuta().getNaziv() : null,
                t.isPonavljajuca(), t.getUcestalost(), t.isPonavljanjeAktivno(), t.getSledeceIzvrsavanje(),
                izvorna != null ? izvorna.getId() : null,
                t.getKorisnik().getId(), t.getKorisnik().getKorisnickoIme());
    }

    public static BeleskaDto beleska(InterneBeleske b) {
        return new BeleskaDto(b.getId(), b.getSadrzaj(), b.getDatumKreiranja(), b.getKorisnik().getId(),
                b.getAutor().getId(), b.getAutor().getKorisnickoIme());
    }
}
