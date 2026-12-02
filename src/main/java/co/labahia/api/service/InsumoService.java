package co.labahia.api.service;

import co.labahia.api.dto.InsumoDtos.ActualizarInsumoRequest;
import co.labahia.api.dto.InsumoDtos.CrearInsumoRequest;
import co.labahia.api.dto.InsumoDtos.InsumoResponse;
import java.util.List;

/** Gestión del catálogo de insumos (CRUD). Los cambios de stock están en {@link InventarioService}. */
public interface InsumoService {

    InsumoResponse crear(CrearInsumoRequest request);

    List<InsumoResponse> listar();

    InsumoResponse obtener(Long id);

    InsumoResponse actualizar(Long id, ActualizarInsumoRequest request);

    void desactivar(Long id);
}
