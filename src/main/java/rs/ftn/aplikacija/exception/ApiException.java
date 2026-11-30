package rs.ftn.aplikacija.exception;

import org.springframework.http.HttpStatus;

/** Greska sa HTTP statusom i porukom koja se vraca frontendu. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String poruka) {
        super(poruka);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static ApiException nijePronadjeno(String poruka) {
        return new ApiException(HttpStatus.NOT_FOUND, poruka);
    }

    public static ApiException losZahtev(String poruka) {
        return new ApiException(HttpStatus.BAD_REQUEST, poruka);
    }

    public static ApiException konflikt(String poruka) {
        return new ApiException(HttpStatus.CONFLICT, poruka);
    }

    public static ApiException zabranjeno(String poruka) {
        return new ApiException(HttpStatus.FORBIDDEN, poruka);
    }

    public static ApiException neautorizovan(String poruka) {
        return new ApiException(HttpStatus.UNAUTHORIZED, poruka);
    }
}
