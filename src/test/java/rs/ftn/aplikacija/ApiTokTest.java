package rs.ftn.aplikacija;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import rs.ftn.aplikacija.service.TransakcijaService;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Prolazi kroz glavne funkcionalnosti iz specifikacije preko REST API-ja. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiTokTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper om;

    @Autowired
    private TransakcijaService transakcijaService;

    @Test
    void javniEndpointiIZastita() throws Exception {
        JsonNode broj = zahtev(get("/api/javno/broj-korisnika"), null, null, status().isOk());
        assertThat(broj.get("brojKorisnika").asLong()).isGreaterThanOrEqualTo(1);

        mvc.perform(get("/api/novcanici")).andExpect(status().isUnauthorized());

        String token = registruj("zastita1");
        zahtev(get("/api/admin/dashboard"), token, null, status().isForbidden());
        zahtev(get("/api/profil"), token, null, status().isOk());
    }

    @Test
    void tokKorisnika() throws Exception {
        String token = registruj("tok1");
        LocalDate danas = LocalDate.now();

        // 2.4 - predefinisane kategorije su dodeljene
        JsonNode kategorije = zahtev(get("/api/kategorije"), token, null, status().isOk());
        assertThat(kategorije.findValuesAsText("naziv")).contains("Hrana", "Plata");
        Long hrana = kategorijaId(token, "Hrana");
        Long plata = kategorijaId(token, "Plata");

        // 2.1 - novcanici
        Long rsd = novcanik(token, "Tekuci", "10000", "RSD", false);
        Long eur = novcanik(token, "Devizni", "100", "EUR", false);

        // 2.2 - trosak smanjuje stanje
        JsonNode trosak = zahtev(post("/api/transakcije"), token, Map.of("naziv", "Kupovina", "iznos", 1500,
                "tip", "TROSAK", "kategorijaId", hrana, "novcanikId", rsd), status().isCreated());
        assertThat(stanje(token, rsd)).isEqualByComparingTo("8500");

        // kategorija mora odgovarati tipu
        zahtev(post("/api/transakcije"), token, Map.of("naziv", "Greska", "iznos", 1, "tip", "PRIHOD",
                "kategorijaId", hrana, "novcanikId", rsd), status().isBadRequest());

        // 2.2 - transfer sa konverzijom: 10 EUR -> 1172.00 RSD
        JsonNode transfer = zahtev(post("/api/transakcije/transfer"), token,
                Map.of("iznos", 10, "izNovcanikId", eur, "uNovcanikId", rsd), status().isCreated());
        assertThat(transfer.get("konvertovaniIznos").decimalValue()).isEqualByComparingTo("1172.00");
        assertThat(stanje(token, rsd)).isEqualByComparingTo("9672");
        assertThat(stanje(token, eur)).isEqualByComparingTo("90");

        // filtriranje: novcanik ukljucuje i dolazni transfer
        assertThat(zahtev(get("/api/transakcije?novcanikId=" + rsd), token, null, status().isOk())
                .get("ukupnoElemenata").asLong()).isEqualTo(2);
        assertThat(zahtev(get("/api/transakcije?kategorijaId=" + hrana + "&minIznos=1000&maxIznos=2000"),
                token, null, status().isOk()).get("ukupnoElemenata").asLong()).isEqualTo(1);

        // 2.3 - ponavljajuca transakcija od pre 2 meseca -> odmah se generisu 2 propustena meseca
        JsonNode plataT = zahtev(post("/api/transakcije"), token, Map.of("naziv", "Plata", "iznos", 50000,
                "tip", "PRIHOD", "kategorijaId", plata, "novcanikId", rsd,
                "datumTransakcije", danas.minusMonths(2).toString(), "ponavljajuca", true,
                "ucestalost", "MESECNA"), status().isCreated());
        assertThat(stanje(token, rsd)).isEqualByComparingTo("159672");
        assertThat(zahtev(get("/api/transakcije?pretraga=Plata"), token, null, status().isOk())
                .get("ukupnoElemenata").asLong()).isEqualTo(3);
        assertThat(zahtev(get("/api/transakcije/ponavljajuce"), token, null, status().isOk()).size()).isEqualTo(1);

        // iskljucivanje ponavljanja - scheduler vise ne generise
        JsonNode iskljucena = zahtev(put("/api/transakcije/" + plataT.get("id").asLong() + "/ponavljanje"), token,
                Map.of("aktivno", false), status().isOk());
        assertThat(iskljucena.get("ponavljanjeAktivno").asBoolean()).isFalse();
        transakcijaService.generisiDospele(danas.plusMonths(3));
        assertThat(stanje(token, rsd)).isEqualByComparingTo("159672");

        // 2.6 - statistika
        JsonNode pregled = zahtev(get("/api/statistika/pregled?grupisanje=MESEC"), token, null, status().isOk());
        assertThat(pregled.get("ukupnoPrihodi").decimalValue()).isEqualByComparingTo("150000");
        assertThat(pregled.get("ukupnoTroskovi").decimalValue()).isEqualByComparingTo("1500");
        assertThat(zahtev(get("/api/statistika/top-troskovi"), token, null, status().isOk()).size()).isEqualTo(1);
        assertThat(zahtev(get("/api/statistika/po-kategorijama"), token, null, status().isOk())
                .get("stavke").get(0).get("naziv").asText()).isEqualTo("Hrana");

        // brisanje vraca stanje
        zahtev(delete("/api/transakcije/" + trosak.get("id").asLong()), token, null, status().isNoContent());
        assertThat(stanje(token, rsd)).isEqualByComparingTo("161172");

        // 2.5 - cilj stednje sa novim stednim novcanikom + uplata transferom
        Map<String, Object> noviNovcanik = Map.of("naziv", "Stednja", "pocetnoStanje", 0,
                "valutaId", valutaId("EUR"), "stedni", true);
        JsonNode cilj = zahtev(post("/api/ciljevi"), token, Map.of("naziv", "More", "ciljniIznos", 500,
                "rok", danas.plusMonths(6).toString(), "noviNovcanik", noviNovcanik), status().isCreated());
        zahtev(post("/api/transakcije/transfer"), token, Map.of("iznos", 50, "izNovcanikId", eur,
                "uNovcanikId", cilj.get("novcanikId").asLong()), status().isCreated());
        Long ciljId = cilj.get("id").asLong();
        assertThat(zahtev(get("/api/ciljevi/" + ciljId), token, null, status().isOk())
                .get("procenat").decimalValue()).isEqualByComparingTo("10");
        JsonNode tacke = zahtev(get("/api/ciljevi/" + ciljId + "/napredak"), token, null, status().isOk())
                .get("tacke");
        assertThat(tacke.get(tacke.size() - 1).get("stanje").decimalValue()).isEqualByComparingTo("50");

        // korisnik ne vidi tudje novcanike
        String drugi = registruj("tok2");
        zahtev(get("/api/novcanici/" + rsd), drugi, null, status().isNotFound());
        zahtev(delete("/api/novcanici/" + rsd), drugi, null, status().isNotFound());

        // arhiviran novcanik ne prima transakcije
        zahtev(put("/api/novcanici/" + rsd + "/arhiviraj"), token, null, status().isOk());
        zahtev(post("/api/transakcije"), token, Map.of("naziv", "Posle arhive", "iznos", 1, "tip", "TROSAK",
                "kategorijaId", hrana, "novcanikId", rsd), status().isBadRequest());
    }

    @Test
    void administrator() throws Exception {
        String admin = zahtev(post("/api/auth/prijava"), null,
                Map.of("korisnickoIme", "admin", "lozinka", "admin123"), status().isOk()).get("token").asText();

        // 3.1 - blokiranje
        String korisnikToken = registruj("blok1");
        Long id = zahtev(get("/api/admin/korisnici?pretraga=blok1"), admin, null, status().isOk())
                .get(0).get("id").asLong();
        zahtev(put("/api/admin/korisnici/" + id + "/blokiraj"), admin, null, status().isOk());
        zahtev(post("/api/auth/prijava"), null, Map.of("korisnickoIme", "blok1", "lozinka", "lozinka123"),
                status().isForbidden());
        zahtev(get("/api/profil"), korisnikToken, null, status().isUnauthorized());
        zahtev(put("/api/admin/korisnici/" + id + "/odblokiraj"), admin, null, status().isOk());
        zahtev(post("/api/auth/prijava"), null, Map.of("korisnickoIme", "blok1", "lozinka", "lozinka123"),
                status().isOk());

        // 3.1 - interne beleske
        zahtev(post("/api/admin/korisnici/" + id + "/beleske"), admin, Map.of("sadrzaj", "Proveriti nalog"),
                status().isCreated());
        assertThat(zahtev(get("/api/admin/korisnici/" + id + "/beleske"), admin, null, status().isOk()).size())
                .isEqualTo(1);

        // 3.2 - nova predefinisana kategorija ide samo novim korisnicima, deaktivirana vise ne
        int pre = zahtev(get("/api/kategorije"), registruj("kat1"), null, status().isOk()).size();
        Long novaKat = zahtev(post("/api/admin/kategorije"), admin, Map.of("naziv", "Kućni ljubimci", "tip", "TROSAK"),
                status().isCreated()).get("id").asLong();
        assertThat(zahtev(get("/api/kategorije"), registruj("kat2"), null, status().isOk()).size()).isEqualTo(pre + 1);
        zahtev(put("/api/admin/kategorije/" + novaKat + "/deaktiviraj"), admin, null, status().isOk());
        assertThat(zahtev(get("/api/kategorije"), registruj("kat3"), null, status().isOk()).size()).isEqualTo(pre);

        // 3.3 - valute
        Long jpy = zahtev(post("/api/admin/valute"), admin, Map.of("naziv", "jpy", "vrednost", 160),
                status().isCreated()).get("id").asLong();
        JsonNode izmenjena = zahtev(put("/api/admin/valute/" + jpy), admin, Map.of("naziv", "JPY", "vrednost", 162.5),
                status().isOk());
        assertThat(izmenjena.get("vrednost").decimalValue()).isEqualByComparingTo("162.5");

        // 3.4 - monitoring: demo korisnik ima platu, sortiranje po iznosu
        assertThat(zahtev(get("/api/admin/transakcije?kategorijaNaziv=plata"), admin, null, status().isOk())
                .get("ukupnoElemenata").asLong()).isGreaterThanOrEqualTo(3);
        JsonNode sortirane = zahtev(get("/api/admin/transakcije?sortiraj=iznos&smer=desc"), admin, null,
                status().isOk()).get("sadrzaj");
        assertThat(sortirane.get(0).get("iznos").decimalValue())
                .isGreaterThanOrEqualTo(sortirane.get(1).get("iznos").decimalValue());

        // 3.5 - dashboard
        JsonNode dashboard = zahtev(get("/api/admin/dashboard"), admin, null, status().isOk());
        assertThat(dashboard.get("ukupnoKorisnika").asLong()).isGreaterThanOrEqualTo(1);
        assertThat(dashboard.get("aktivnihKorisnika").asLong()).isGreaterThanOrEqualTo(1);
        assertThat(dashboard.get("top10Poslednjih30Dana").size()).isGreaterThan(0);
        assertThat(dashboard.get("top10Poslednja2Minuta").isArray()).isTrue();
    }

    // ---------------- pomocne metode ----------------

    private String registruj(String korisnickoIme) throws Exception {
        Map<String, Object> telo = new HashMap<>();
        telo.put("ime", "Test");
        telo.put("prezime", "Testic");
        telo.put("korisnickoIme", korisnickoIme);
        telo.put("mejl", korisnickoIme + "@test.rs");
        telo.put("lozinka", "lozinka123");
        telo.put("valutaId", valutaId("RSD"));
        return zahtev(post("/api/auth/registracija"), null, telo, status().isCreated()).get("token").asText();
    }

    private Long valutaId(String naziv) throws Exception {
        for (JsonNode v : zahtev(get("/api/valute"), null, null, status().isOk())) {
            if (v.get("naziv").asText().equals(naziv)) {
                return v.get("id").asLong();
            }
        }
        throw new IllegalStateException("Nema valute " + naziv);
    }

    private Long kategorijaId(String token, String naziv) throws Exception {
        for (JsonNode k : zahtev(get("/api/kategorije"), token, null, status().isOk())) {
            if (k.get("naziv").asText().equals(naziv)) {
                return k.get("id").asLong();
            }
        }
        throw new IllegalStateException("Nema kategorije " + naziv);
    }

    private Long novcanik(String token, String naziv, String pocetno, String valuta, boolean stedni) throws Exception {
        return zahtev(post("/api/novcanici"), token, Map.of("naziv", naziv, "pocetnoStanje", new BigDecimal(pocetno),
                "valutaId", valutaId(valuta), "stedni", stedni), status().isCreated()).get("id").asLong();
    }

    private BigDecimal stanje(String token, Long novcanikId) throws Exception {
        return zahtev(get("/api/novcanici/" + novcanikId), token, null, status().isOk())
                .get("trenutnoStanje").decimalValue();
    }

    private JsonNode zahtev(MockHttpServletRequestBuilder req, String token, Object telo, ResultMatcher ocekivano)
            throws Exception {
        if (token != null) {
            req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (telo != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsString(telo));
        }
        String odgovor = mvc.perform(req).andExpect(ocekivano).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        return odgovor.isBlank() ? om.nullNode() : om.readTree(odgovor);
    }
}
