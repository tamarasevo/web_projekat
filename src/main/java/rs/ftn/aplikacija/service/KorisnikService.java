package rs.ftn.aplikacija.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import rs.ftn.aplikacija.dto.KorisnikDto;
import rs.ftn.aplikacija.dto.ProfilDto;
import rs.ftn.aplikacija.entity.klase.Korisnik;
import rs.ftn.aplikacija.entity.klase.enums.Uloga;
import rs.ftn.aplikacija.exception.ApiException;
import rs.ftn.aplikacija.repository.KorisnikRepository;
import rs.ftn.aplikacija.util.DtoMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class KorisnikService {

    private static final String SLIKE_URL = "/uploads/profilne/";
    private static final Set<String> DOZVOLJENE_EKSTENZIJE = Set.of("jpg", "jpeg", "png", "gif", "webp");

    private final KorisnikRepository korisnikRepository;
    private final ValutaService valutaService;
    private final PasswordEncoder passwordEncoder;
    private final Path folderSlika;

    public KorisnikService(KorisnikRepository korisnikRepository, ValutaService valutaService,
                           PasswordEncoder passwordEncoder, @Value("${app.upload-dir}") String uploadDir) {
        this.korisnikRepository = korisnikRepository;
        this.valutaService = valutaService;
        this.passwordEncoder = passwordEncoder;
        this.folderSlika = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("profilne");
    }

    public Korisnik pronadji(Long id) {
        return korisnikRepository.findById(id)
                .orElseThrow(() -> ApiException.nijePronadjeno("Korisnik ne postoji"));
    }

    /** Za pocetnu stranicu (1): samo broj registrovanih korisnika, bez podataka o njima. */
    public long brojRegistrovanih() {
        return korisnikRepository.countByUloga(Uloga.KORISNIK);
    }

    // ---------------- profil (2.7) ----------------

    public KorisnikDto profil(Long id) {
        return DtoMapper.korisnik(pronadji(id));
    }

    @Transactional
    public KorisnikDto izmeniProfil(Long id, ProfilDto.IzmenaZahtev z) {
        Korisnik k = pronadji(id);
        String korisnickoIme = z.korisnickoIme().trim();
        String mejl = z.mejl().trim().toLowerCase();
        if (korisnikRepository.existsByKorisnickoImeIgnoreCaseAndIdNot(korisnickoIme, id)) {
            throw ApiException.konflikt("Korisnicko ime je zauzeto");
        }
        if (korisnikRepository.existsByMejlIgnoreCaseAndIdNot(mejl, id)) {
            throw ApiException.konflikt("Mejl je vec u upotrebi");
        }
        k.setIme(z.ime().trim());
        k.setPrezime(z.prezime().trim());
        k.setKorisnickoIme(korisnickoIme);
        k.setMejl(mejl);
        k.setDatumRodjenja(z.datumRodjenja());
        if (z.valutaId() != null) {
            k.setValuta(valutaService.pronadji(z.valutaId()));
        }
        return DtoMapper.korisnik(k);
    }

    @Transactional
    public void promeniLozinku(Long id, ProfilDto.PromenaLozinkeZahtev z) {
        Korisnik k = pronadji(id);
        if (!passwordEncoder.matches(z.staraLozinka(), k.getLozinkaHash())) {
            throw ApiException.losZahtev("Stara lozinka nije tacna");
        }
        k.setLozinkaHash(passwordEncoder.encode(z.novaLozinka()));
    }

    @Transactional
    public KorisnikDto otpremiSliku(Long id, MultipartFile fajl) {
        Korisnik k = pronadji(id);
        if (fajl == null || fajl.isEmpty()) {
            throw ApiException.losZahtev("Fajl je prazan");
        }
        if (fajl.getContentType() == null || !fajl.getContentType().startsWith("image/")) {
            throw ApiException.losZahtev("Dozvoljene su samo slike");
        }
        String ekstenzija = ekstenzija(fajl.getOriginalFilename());
        if (!DOZVOLJENE_EKSTENZIJE.contains(ekstenzija)) {
            throw ApiException.losZahtev("Dozvoljeni formati: " + DOZVOLJENE_EKSTENZIJE);
        }
        String ime = "korisnik-" + id + "-" + UUID.randomUUID() + "." + ekstenzija;
        try (InputStream in = fajl.getInputStream()) {
            Files.createDirectories(folderSlika);
            Files.copy(in, folderSlika.resolve(ime), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Slika nije sacuvana");
        }
        obrisiStaruSliku(k.getProfilnaSlika());
        k.setProfilnaSlika(SLIKE_URL + ime);
        return DtoMapper.korisnik(k);
    }

    // ---------------- administrator (3.1) ----------------

    public List<KorisnikDto> sviKorisnici(String pretraga) {
        String p = pretraga == null ? "" : pretraga.trim().toLowerCase();
        return korisnikRepository.findAllByOrderByIdAsc().stream()
                .filter(k -> p.isEmpty()
                        || (k.getIme() + " " + k.getPrezime() + " " + k.getKorisnickoIme() + " " + k.getMejl())
                        .toLowerCase().contains(p))
                .map(DtoMapper::korisnik)
                .toList();
    }

    @Transactional
    public KorisnikDto postaviBlokiran(Long id, boolean blokiran, Long adminId) {
        if (id.equals(adminId)) {
            throw ApiException.losZahtev("Ne mozete blokirati sami sebe");
        }
        Korisnik k = pronadji(id);
        if (k.getUloga() == Uloga.ADMINISTRATOR) {
            throw ApiException.losZahtev("Administrator se ne moze blokirati");
        }
        k.setBlokiran(blokiran);
        return DtoMapper.korisnik(k);
    }

    private static String ekstenzija(String imeFajla) {
        if (imeFajla == null || !imeFajla.contains(".")) {
            return "";
        }
        return imeFajla.substring(imeFajla.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private void obrisiStaruSliku(String putanja) {
        if (putanja != null && putanja.startsWith(SLIKE_URL)) {
            try {
                Files.deleteIfExists(folderSlika.resolve(putanja.substring(SLIKE_URL.length())));
            } catch (IOException ignored) {
                // stara slika nije kriticna
            }
        }
    }
}
