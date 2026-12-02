package co.labahia.api.domain.exception;

/**
 * 409: no hay inventario suficiente (RN-01, RN-02).
 * <p>El GlobalExceptionHandler la traduce a HTTP, así los servicios no dependen de la capa web.
 */
public class StockInsuficienteException extends ReglaNegocioException {

    public StockInsuficienteException(String mensaje) {
        super(mensaje);
    }
}
