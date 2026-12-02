package co.labahia.api.service.impl;

import co.labahia.api.domain.exception.RecursoDuplicadoException;
import co.labahia.api.domain.exception.RecursoNoEncontradoException;
import co.labahia.api.domain.exception.ReglaNegocioException;
import co.labahia.api.domain.model.Insumo;
import co.labahia.api.domain.model.LineaReceta;
import co.labahia.api.domain.model.Producto;
import co.labahia.api.dto.ProductoDtos.ActualizarProductoRequest;
import co.labahia.api.dto.ProductoDtos.CrearProductoRequest;
import co.labahia.api.dto.ProductoDtos.DisponibilidadResponse;
import co.labahia.api.dto.ProductoDtos.LineaRecetaRequest;
import co.labahia.api.dto.ProductoDtos.ProductoResponse;
import co.labahia.api.mapper.ProductoMapper;
import co.labahia.api.repository.InsumoRepository;
import co.labahia.api.repository.ProductoRepository;
import co.labahia.api.service.ProductoService;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductoServiceImpl implements ProductoService {

    private final ProductoRepository productos;
    private final InsumoRepository insumos;

    public ProductoServiceImpl(ProductoRepository productos, InsumoRepository insumos) {
        this.productos = productos;
        this.insumos = insumos;
    }

    @Override
    public ProductoResponse crear(CrearProductoRequest request) {
        if (productos.existsByNombreIgnoreCase(request.nombre().trim())) {
            throw new RecursoDuplicadoException("Ya existe un producto llamado " + request.nombre().trim() + ".");
        }
        Producto producto = new Producto(request.nombre(), request.categoria(), request.precio());
        producto.definirReceta(construirReceta(request.receta()));
        return ProductoMapper.toResponse(productos.save(producto));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponse> listar() {
        return productos.findByActivoTrueOrderByNombre().stream().map(ProductoMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long id) {
        return ProductoMapper.toResponse(buscar(id));
    }

    @Override
    public ProductoResponse actualizar(Long id, ActualizarProductoRequest request) {
        Producto producto = buscar(id);
        if (productos.existsByNombreIgnoreCaseAndIdNot(request.nombre().trim(), id)) {
            throw new RecursoDuplicadoException("Ya existe otro producto llamado " + request.nombre().trim() + ".");
        }
        producto.actualizarDatos(request.nombre(), request.categoria(), request.precio());
        producto.definirReceta(construirReceta(request.receta()));
        return ProductoMapper.toResponse(producto);
    }

    /** Borrado lógico: las ventas pasadas siguen apuntando al producto. */
    @Override
    public void desactivar(Long id) {
        buscar(id).desactivar();
    }

    /** RN-09: unidades posibles = mínimo, entre los insumos de la receta, de (stock / cantidad por unidad). */
    @Override
    @Transactional(readOnly = true)
    public DisponibilidadResponse disponibilidad(Long id) {
        Producto producto = buscar(id);
        long minimo = Long.MAX_VALUE;
        String limitante = null;
        for (LineaReceta linea : producto.getReceta()) {
            long posibles = linea.getInsumo().getCantidadActual()
                    .divide(linea.getCantidadPorUnidad(), 0, RoundingMode.FLOOR).longValue();
            if (posibles < minimo) {
                minimo = posibles;
                limitante = linea.getInsumo().getNombre();
            }
        }
        return new DisponibilidadResponse(producto.getId(), producto.getNombre(),
                minimo == Long.MAX_VALUE ? 0 : minimo, limitante);
    }

    private List<LineaReceta> construirReceta(List<LineaRecetaRequest> lineas) {
        return lineas.stream().map(l -> {
            Insumo insumo = insumos.findById(l.insumoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Insumo", l.insumoId()));
            if (!insumo.isActivo()) {
                throw new ReglaNegocioException("El insumo " + insumo.getNombre() + " está inactivo.");
            }
            return new LineaReceta(insumo, l.cantidadPorUnidad());
        }).toList();
    }

    private Producto buscar(Long id) {
        return productos.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Producto", id));
    }
}
