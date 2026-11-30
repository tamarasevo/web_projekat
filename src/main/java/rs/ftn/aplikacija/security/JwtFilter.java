package rs.ftn.aplikacija.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;
import rs.ftn.aplikacija.entity.klase.Korisnik;
import rs.ftn.aplikacija.repository.KorisnikRepository;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cita JWT iz zaglavlja "Authorization: Bearer ..." ili iz kolacica "token".
 * Blokirani korisnici se ne autentifikuju (dobijaju 401).
 */
public class JwtFilter extends OncePerRequestFilter {

    public static final String COOKIE = "token";

    private final JwtService jwtService;
    private final KorisnikRepository korisnikRepository;

    public JwtFilter(JwtService jwtService, KorisnikRepository korisnikRepository) {
        this.jwtService = jwtService;
        this.korisnikRepository = korisnikRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = procitajToken(request);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Long id = jwtService.izvuciId(token);
                korisnikRepository.findById(id)
                        .filter(k -> !k.isBlokiran())
                        .ifPresent(k -> autentifikuj(k, request));
            } catch (JwtException | IllegalArgumentException e) {
                // nevazeci ili istekao token - zahtev ide dalje kao neprijavljen
            }
        }
        chain.doFilter(request, response);
    }

    private void autentifikuj(Korisnik k, HttpServletRequest request) {
        TrenutniKorisnik principal = new TrenutniKorisnik(k.getId(), k.getKorisnickoIme(), k.getUloga());
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + k.getUloga().name())));
        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(auth);

        // aktivnost belezimo najvise jednom u 5 minuta
        LocalDateTime sada = LocalDateTime.now();
        if (k.getPoslednjaAktivnost() == null || k.getPoslednjaAktivnost().isBefore(sada.minusMinutes(5))) {
            korisnikRepository.azurirajAktivnost(k.getId(), sada);
        }
    }

    private String procitajToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if (COOKIE.equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                    return c.getValue();
                }
            }
        }
        return null;
    }
}
