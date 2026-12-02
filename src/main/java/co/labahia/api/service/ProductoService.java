package co.labahia.api.service;

import co.labahia.api.dto.ProductoDtos.ActualizarProductoRequest;
import co.labahia.api.dto.ProductoDtos.CrearProductoRequest;
import co.labahia.api.dto.ProductoDtos.DisponibilidadResponse;
import co.labahia.api.dto.ProductoDtos.ProductoResponse;
import java.util.List;

/** Gestión de productos del menú y de sus recetas. */
public interface ProductoService {

    ProductoResponse crear(CrearProductoRequest request);

    List<ProductoResponse> listar();

    ProductoResponse obtener(Long id);

    ProductoResponse actualizar(Long id, ActualizarProductoRequest request);

    void desactivar(Long id);

    DisponibilidadResponse disponibilidad(Long id);
}
