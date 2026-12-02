package co.labahia.api.dto;

import co.labahia.api.domain.model.UnidadMedida;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** DTO (records inmutables) de insumos y movimientos de inventario. */
public final class InsumoDtos {

    private InsumoDtos() {
    }

    public record CrearInsumoRequest(
            @Schema(example = "Queso mozzarella") @NotBlank @Size(max = 80) String nombre,
            @Schema(example = "Lácteos") @NotBlank @Size(max = 40) String categoria,
            @Schema(example = "GRAMO") @NotNull UnidadMedida unidad,
            @Schema(example = "5000", description = "Cantidad inicial (en la unidad base)") @NotNull @PositiveOrZero BigDecimal cantidadInicial,
            @Schema(example = "2000") @NotNull @PositiveOrZero BigDecimal stockMinimo) {
    }

    public record ActualizarInsumoRequest(
            @NotBlank @Size(max = 80) String nombre,
            @NotBlank @Size(max = 40) String categoria,
            @NotNull @PositiveOrZero BigDecimal stockMinimo) {
    }

    public record EntradaInventarioRequest(
            @Schema(example = "3000") @NotNull @Positive BigDecimal cantidad,
            @Schema(example = "Compra a proveedor, factura 1520") @NotBlank @Size(max = 200) String motivo) {
    }

    public record AjusteInventarioRequest(
            @Schema(example = "4870", description = "Cantidad real contada") @NotNull @PositiveOrZero BigDecimal cantidadContada,
            @Schema(example = "Conteo físico de cierre") @NotBlank @Size(max = 200) String motivo) {
    }

    public record InsumoResponse(Long id, String nombre, String categoria, UnidadMedida unidad,
                                 BigDecimal cantidadActual, BigDecimal stockMinimo, boolean enAlerta,
                                 boolean activo, OffsetDateTime actualizadoEn) {
    }

    public record MovimientoResponse(Long id, String tipo, BigDecimal cantidad, BigDecimal saldo,
                                     String motivo, Long ventaId, OffsetDateTime fecha) {
    }
}
