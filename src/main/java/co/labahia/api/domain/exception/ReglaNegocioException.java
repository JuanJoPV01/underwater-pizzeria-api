package co.labahia.api.domain.exception;

/**
 * 422: la operación viola una regla de negocio.
 * <p>El GlobalExceptionHandler la traduce a HTTP, así los servicios no dependen de la capa web.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
