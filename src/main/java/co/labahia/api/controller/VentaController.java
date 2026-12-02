package co.labahia.api.controller;

import co.labahia.api.dto.VentaDtos.*;
import co.labahia.api.service.VentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ventas")
@Tag(name = "3. Ventas y reportes")
public class VentaController {

    private final VentaService ventaService;

    public VentaController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @PostMapping
    @Operation(summary = "Registrar una venta (descuenta inventario según las recetas)")
    public ResponseEntity<VentaResponse> registrar(@Valid @RequestBody RegistrarVentaRequest request) {
        VentaResponse venta = ventaService.registrar(request);
        return ResponseEntity.created(URI.create("/api/v1/ventas/" + venta.id())).body(venta);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar una venta")
    public VentaResponse obtener(@PathVariable Long id) {
        return ventaService.obtener(id);
    }

    @GetMapping
    @Operation(summary = "Listar las ventas de un día (por defecto, hoy en hora de Colombia)")
    public List<VentaResponse> listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ventaService.listarDelDia(fechaOHoy(fecha));
    }

    @PostMapping("/{id}/anulacion")
    @Operation(summary = "Anular una venta (devuelve los insumos al inventario)")
    public VentaResponse anular(@PathVariable Long id, @Valid @RequestBody AnularVentaRequest request) {
        return ventaService.anular(id, request);
    }

    @GetMapping("/resumen")
    @Operation(summary = "Resumen del día: total vendido y productos más vendidos")
    public ResumenDiaResponse resumen(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ventaService.resumenDelDia(fechaOHoy(fecha));
    }

    private static LocalDate fechaOHoy(LocalDate fecha) {
        return fecha != null ? fecha : LocalDate.now(ZoneId.of("America/Bogota"));
    }
}
