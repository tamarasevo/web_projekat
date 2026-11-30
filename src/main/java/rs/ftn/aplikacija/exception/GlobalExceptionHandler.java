package rs.ftn.aplikacija.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** Sve greske se vracaju u istom JSON formatu: {status, poruka, polja, vreme}. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    public record Greska(int status, String poruka, Map<String, String> polja, LocalDateTime vreme) {
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Greska> api(ApiException e) {
        return odgovor(e.getStatus(), e.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Greska> validacija(MethodArgumentNotValidException e) {
        Map<String, String> polja = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(fe -> polja.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        return odgovor(HttpStatus.BAD_REQUEST, "Neispravni podaci", polja);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Greska> pogresanTip(MethodArgumentTypeMismatchException e) {
        return odgovor(HttpStatus.BAD_REQUEST, "Neispravna vrednost parametra: " + e.getName(), null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Greska> nedostajeParametar(MissingServletRequestParameterException e) {
        return odgovor(HttpStatus.BAD_REQUEST, "Nedostaje parametar: " + e.getParameterName(), null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Greska> necitljivo(HttpMessageNotReadableException e) {
        return odgovor(HttpStatus.BAD_REQUEST, "Neispravan format zahteva (proverite JSON, datume i enum vrednosti)", null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Greska> prevelikFajl(MaxUploadSizeExceededException e) {
        return odgovor(HttpStatus.PAYLOAD_TOO_LARGE, "Fajl je prevelik (najvise 5MB)", null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Greska> integritet(DataIntegrityViolationException e) {
        return odgovor(HttpStatus.CONFLICT, "Podaci su u konfliktu sa postojecim zapisima", null);
    }

    private ResponseEntity<Greska> odgovor(HttpStatus status, String poruka, Map<String, String> polja) {
        return ResponseEntity.status(status).body(new Greska(status.value(), poruka, polja, LocalDateTime.now()));
    }
}
