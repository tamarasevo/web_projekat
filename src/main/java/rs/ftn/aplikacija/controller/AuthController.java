package rs.ftn.aplikacija.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import rs.ftn.aplikacija.dto.AuthDto;
import rs.ftn.aplikacija.security.JwtFilter;
import rs.ftn.aplikacija.security.JwtService;
import rs.ftn.aplikacija.service.AuthService;

import java.time.Duration;

/**
 * Registracija, prijava i odjava. Token se vraca u telu odgovora (za "Authorization: Bearer ...")
 * i u HttpOnly kolacicu "token" - frontend moze da koristi bilo koji nacin.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/registracija")
    public ResponseEntity<AuthDto.AuthOdgovor> registracija(@Valid @RequestBody AuthDto.RegistracijaZahtev zahtev) {
        AuthDto.AuthOdgovor odgovor = authService.registracija(zahtev);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, kolacic(odgovor.token(), Duration.ofMillis(jwtService.getTrajanjeMs())))
                .body(odgovor);
    }

    @PostMapping("/prijava")
    public ResponseEntity<AuthDto.AuthOdgovor> prijava(@Valid @RequestBody AuthDto.PrijavaZahtev zahtev) {
        AuthDto.AuthOdgovor odgovor = authService.prijava(zahtev);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, kolacic(odgovor.token(), Duration.ofMillis(jwtService.getTrajanjeMs())))
                .body(odgovor);
    }

    @PostMapping("/odjava")
    public ResponseEntity<Void> odjava() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, kolacic("", Duration.ZERO))
                .build();
    }

    private String kolacic(String token, Duration trajanje) {
        return ResponseCookie.from(JwtFilter.COOKIE, token)
                .httpOnly(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(trajanje)
                .build()
                .toString();
    }
}
