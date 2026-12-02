package co.labahia.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** DTO de ventas y reportes. */
public final class VentaDtos {

    private VentaDtos() {
    }

    public record ItemVentaRequest(
            @Schema(example = "1") @NotNull Long productoId,
            @Schema(example = "2") @NotNull @Min(1) @Max(200) Integer cantidad) {
    }

    public record RegistrarVentaRequest(
            @Schema(example = "Caja 1 - Laura") @NotBlank @Size(max = 80) String cajero,
            @NotEmpty(message = "la venta debe tener al menos un producto") List<@Valid ItemVentaRequest> items) {
    }

    public record AnularVentaRequest(
            @Schema(example = "El cliente canceló el pedido") @NotBlank @Size(min = 5, max = 200) String motivo) {
    }

    public record DetalleVentaResponse(Long productoId, String producto, int cantidad, BigDecimal precioUnitario,
                                       BigDecimal subtotal) {
    }

    public record VentaResponse(Long id, OffsetDateTime fecha, String cajero, String estado, BigDecimal total,
                                String motivoAnulacion, List<DetalleVentaResponse> detalles) {
    }

    public record ProductoVendido(String producto, long unidades, BigDecimal total) {
    }

    public record ResumenDiaResponse(LocalDate fecha, long ventasConfirmadas, long ventasAnuladas,
                                     BigDecimal totalVendido, List<ProductoVendido> productos) {
    }
}
