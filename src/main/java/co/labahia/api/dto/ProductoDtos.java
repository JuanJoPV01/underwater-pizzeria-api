package co.labahia.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

/** DTO de productos y recetas. */
public final class ProductoDtos {

    private ProductoDtos() {
    }

    public record LineaRecetaRequest(
            @Schema(example = "1") @NotNull Long insumoId,
            @Schema(example = "150") @NotNull @Positive BigDecimal cantidadPorUnidad) {
    }

    public record CrearProductoRequest(
            @Schema(example = "Pizza Hawaiana mediana") @NotBlank @Size(max = 80) String nombre,
            @Schema(example = "Pizzas") @NotBlank @Size(max = 40) String categoria,
            @Schema(example = "32000") @NotNull @Positive BigDecimal precio,
            @NotEmpty(message = "la receta debe tener al menos un insumo") List<@Valid LineaRecetaRequest> receta) {
    }

    public record ActualizarProductoRequest(
            @NotBlank @Size(max = 80) String nombre,
            @NotBlank @Size(max = 40) String categoria,
            @NotNull @Positive BigDecimal precio,
            @NotEmpty List<@Valid LineaRecetaRequest> receta) {
    }

    public record LineaRecetaResponse(Long insumoId, String insumo, String unidad, BigDecimal cantidadPorUnidad) {
    }

    public record ProductoResponse(Long id, String nombre, String categoria, BigDecimal precio, boolean activo,
                                   List<LineaRecetaResponse> receta) {
    }

    /** Cuántas unidades de un producto se pueden preparar con el inventario actual. */
    public record DisponibilidadResponse(Long productoId, String producto, long unidadesPosibles, String insumoLimitante) {
    }
}
