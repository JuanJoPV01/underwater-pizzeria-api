package co.labahia.api.service.impl;

import co.labahia.api.domain.exception.RecursoDuplicadoException;
import co.labahia.api.domain.exception.RecursoNoEncontradoException;
import co.labahia.api.domain.model.TipoMovimiento;
import co.labahia.api.domain.model.Insumo;
import co.labahia.api.domain.model.MovimientoInventario;
import co.labahia.api.dto.InsumoDtos.ActualizarInsumoRequest;
import co.labahia.api.dto.InsumoDtos.CrearInsumoRequest;
import co.labahia.api.dto.InsumoDtos.InsumoResponse;
import co.labahia.api.mapper.InsumoMapper;
import co.labahia.api.repository.InsumoRepository;
import co.labahia.api.repository.MovimientoInventarioRepository;
import co.labahia.api.service.InsumoService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InsumoServiceImpl implements InsumoService {

    private final InsumoRepository insumos;
    private final MovimientoInventarioRepository movimientos;

    public InsumoServiceImpl(InsumoRepository insumos, MovimientoInventarioRepository movimientos) {
        this.insumos = insumos;
        this.movimientos = movimientos;
    }

    @Override
    public InsumoResponse crear(CrearInsumoRequest request) {
        if (insumos.existsByNombreIgnoreCase(request.nombre().trim())) {      // RN-06
            throw new RecursoDuplicadoException("Ya existe un insumo llamado " + request.nombre().trim() + ".");
        }
        Insumo insumo = new Insumo(request.nombre(), request.categoria(), request.unidad(), request.stockMinimo());
        insumos.save(insumo);
        if (request.cantidadInicial().signum() > 0) {
            insumo.ingresar(request.cantidadInicial());
            movimientos.save(new MovimientoInventario(insumo, TipoMovimiento.INICIAL, request.cantidadInicial(),
                    "Inventario inicial", null));
        }
        return InsumoMapper.toResponse(insumo);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InsumoResponse> listar() {
        return insumos.findByActivoTrueOrderByNombre().stream().map(InsumoMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public InsumoResponse obtener(Long id) {
        return InsumoMapper.toResponse(buscar(id));
    }

    @Override
    public InsumoResponse actualizar(Long id, ActualizarInsumoRequest request) {
        Insumo insumo = buscar(id);
        if (insumos.existsByNombreIgnoreCaseAndIdNot(request.nombre().trim(), id)) {
            throw new RecursoDuplicadoException("Ya existe otro insumo llamado " + request.nombre().trim() + ".");
        }
        insumo.actualizarDatos(request.nombre(), request.categoria(), request.stockMinimo());
        return InsumoMapper.toResponse(insumo);
    }

    /** Borrado lógico: el insumo tiene historial (kardex y ventas) que no se debe perder. */
    @Override
    public void desactivar(Long id) {
        buscar(id).desactivar();
    }

    private Insumo buscar(Long id) {
        return insumos.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Insumo", id));
    }
}
