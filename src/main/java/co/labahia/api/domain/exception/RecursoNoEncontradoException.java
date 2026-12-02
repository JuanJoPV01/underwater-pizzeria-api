package co.labahia.api.domain.exception;

/**
 * 404: el recurso pedido no existe.
 * <p>El GlobalExceptionHandler la traduce a HTTP, así los servicios no dependen de la capa web.
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String recurso, Long id) {
        super(recurso + " con id " + id + " no existe.");
    }
}
