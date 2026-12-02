package co.labahia.api.mapper;

import co.labahia.api.domain.model.DetalleVenta;
import co.labahia.api.domain.model.Venta;
import co.labahia.api.dto.VentaDtos.DetalleVentaResponse;
import co.labahia.api.dto.VentaDtos.VentaResponse;

/** Convierte una venta y sus detalles en DTO de respuesta. */
public final class VentaMapper {

    private VentaMapper() {
    }

    public static VentaResponse toResponse(Venta v) {
        return new VentaResponse(v.getId(), v.getFecha(), v.getCajero(), v.getEstado().name(), v.getTotal(),
                v.getMotivoAnulacion(), v.getDetalles().stream().map(VentaMapper::toResponse).toList());
    }

    private static DetalleVentaResponse toResponse(DetalleVenta d) {
        return new DetalleVentaResponse(d.getProducto().getId(), d.getNombreProducto(), d.getCantidad(),
                d.getPrecioUnitario(), d.getSubtotal());
    }
}
