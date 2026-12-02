package co.labahia.api.mapper;

import co.labahia.api.domain.model.LineaReceta;
import co.labahia.api.domain.model.Producto;
import co.labahia.api.dto.ProductoDtos.LineaRecetaResponse;
import co.labahia.api.dto.ProductoDtos.ProductoResponse;

/** Convierte un producto y su receta en DTO de respuesta. */
public final class ProductoMapper {

    private ProductoMapper() {
    }

    public static ProductoResponse toResponse(Producto p) {
        return new ProductoResponse(p.getId(), p.getNombre(), p.getCategoria(), p.getPrecio(), p.isActivo(),
                p.getReceta().stream().map(ProductoMapper::toResponse).toList());
    }

    private static LineaRecetaResponse toResponse(LineaReceta l) {
        return new LineaRecetaResponse(l.getInsumo().getId(), l.getInsumo().getNombre(),
                l.getInsumo().getUnidad().name(), l.getCantidadPorUnidad().stripTrailingZeros());
    }
}
