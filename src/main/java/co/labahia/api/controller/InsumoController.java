package co.labahia.api.controller;

import co.labahia.api.dto.InsumoDtos.*;
import co.labahia.api.service.InsumoService;
import co.labahia.api.service.InventarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Endpoints de insumos e inventario. El controlador solo traduce HTTP ⇄ DTO y delega en los servicios. */
@RestController
@RequestMapping("/api/v1/insumos")
@Tag(name = "1. Insumos e inventario")
public class InsumoController {

    private final InsumoService insumoService;
    private final InventarioService inventarioService;

    public InsumoController(InsumoService insumoService, InventarioService inventarioService) {
        this.insumoService = insumoService;
        this.inventarioService = inventarioService;
    }

    @PostMapping
    @Operation(summary = "Registrar un insumo (con su cantidad inicial)")
    public ResponseEntity<InsumoResponse> crear(@Valid @RequestBody CrearInsumoRequest request) {
        InsumoResponse creado = insumoService.crear(request);
        return ResponseEntity.created(URI.create("/api/v1/insumos/" + creado.id())).body(creado);
    }

    @GetMapping
    @Operation(summary = "Listar insumos activos")
    public List<InsumoResponse> listar() {
        return insumoService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un insumo")
    public InsumoResponse obtener(@PathVariable Long id) {
        return insumoService.obtener(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar nombre, categoría y stock mínimo")
    public InsumoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ActualizarInsumoRequest request) {
        return insumoService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Desactivar un insumo (borrado lógico)")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        insumoService.desactivar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/entradas")
    @Operation(summary = "Registrar entrada de mercancía (compra)")
    public InsumoResponse entrada(@PathVariable Long id, @Valid @RequestBody EntradaInventarioRequest request) {
        return inventarioService.registrarEntrada(id, request);
    }

    @PostMapping("/{id}/ajustes")
    @Operation(summary = "Ajustar el stock por conteo físico")
    public InsumoResponse ajuste(@PathVariable Long id, @Valid @RequestBody AjusteInventarioRequest request) {
        return inventarioService.ajustarPorConteo(id, request);
    }

    @GetMapping("/{id}/movimientos")
    @Operation(summary = "Kardex: historial de movimientos del insumo")
    public List<MovimientoResponse> kardex(@PathVariable Long id) {
        return inventarioService.kardex(id);
    }

    @GetMapping("/alertas")
    @Operation(summary = "Insumos con stock en o por debajo del mínimo")
    public List<InsumoResponse> alertas() {
        return inventarioService.alertasStockBajo();
    }
}
