package co.labahia.api.dto;

import java.time.OffsetDateTime;
import java.util.List;

/** Formato único de error de la API. */
public record ErrorResponse(int status, String error, String mensaje, String ruta, OffsetDateTime fecha,
                            List<String> detalles) {
}
