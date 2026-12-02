package co.labahia.api.domain.exception;

/**
 * 409: ya existe un recurso con ese dato único (RN-06).
 * <p>El GlobalExceptionHandler la traduce a HTTP, así los servicios no dependen de la capa web.
 */
public class RecursoDuplicadoException extends RuntimeException {

    public RecursoDuplicadoException(String mensaje) {
        super(mensaje);
    }
}
