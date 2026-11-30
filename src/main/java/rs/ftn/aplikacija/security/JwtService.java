package rs.ftn.aplikacija.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import rs.ftn.aplikacija.entity.klase.Korisnik;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey kljuc;
    private final long trajanjeMs;

    public JwtService(@Value("${app.jwt.tajna}") String tajna,
                      @Value("${app.jwt.trajanje-ms}") long trajanjeMs) {
        this.kljuc = Keys.hmacShaKeyFor(tajna.getBytes(StandardCharsets.UTF_8));
        this.trajanjeMs = trajanjeMs;
    }

    public String generisi(Korisnik k) {
        Date sada = new Date();
        return Jwts.builder()
                .subject(String.valueOf(k.getId()))
                .claim("korisnickoIme", k.getKorisnickoIme())
                .claim("uloga", k.getUloga().name())
                .issuedAt(sada)
                .expiration(new Date(sada.getTime() + trajanjeMs))
                .signWith(kljuc)
                .compact();
    }

    /** Baca JwtException ako token nije validan ili je istekao. */
    public Long izvuciId(String token) {
        String subject = Jwts.parser().verifyWith(kljuc).build()
                .parseSignedClaims(token).getPayload().getSubject();
        return Long.valueOf(subject);
    }

    public long getTrajanjeMs() {
        return trajanjeMs;
    }
}
