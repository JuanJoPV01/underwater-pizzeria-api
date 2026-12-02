package co.labahia.api.mapper;

import co.labahia.api.domain.model.Insumo;
import co.labahia.api.domain.model.MovimientoInventario;
import co.labahia.api.dto.InsumoDtos.InsumoResponse;
import co.labahia.api.dto.InsumoDtos.MovimientoResponse;

/** Convierte las entidades del módulo de insumos en DTO. Las entidades nunca salen directamente por la API. */
public final class InsumoMapper {

    private InsumoMapper() {
    }

    public static InsumoResponse toResponse(Insumo i) {
        return new InsumoResponse(i.getId(), i.getNombre(), i.getCategoria(), i.getUnidad(),
                i.getCantidadActual().stripTrailingZeros(), i.getStockMinimo().stripTrailingZeros(), i.enAlerta(),
                i.isActivo(), i.getActualizadoEn());
    }

    public static MovimientoResponse toResponse(MovimientoInventario m) {
        return new MovimientoResponse(m.getId(), m.getTipo().name(), m.getCantidad().stripTrailingZeros(),
                m.getSaldo().stripTrailingZeros(), m.getMotivo(), m.getVentaId(), m.getFecha());
    }
}
