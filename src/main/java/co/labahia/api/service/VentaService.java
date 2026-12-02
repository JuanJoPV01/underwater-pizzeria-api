package co.labahia.api.service;

import co.labahia.api.dto.VentaDtos.AnularVentaRequest;
import co.labahia.api.dto.VentaDtos.RegistrarVentaRequest;
import co.labahia.api.dto.VentaDtos.ResumenDiaResponse;
import co.labahia.api.dto.VentaDtos.VentaResponse;
import java.time.LocalDate;
import java.util.List;

/** Registro y anulación de ventas, con descuento y devolución automática de inventario. */
public interface VentaService {

    VentaResponse registrar(RegistrarVentaRequest request);

    VentaResponse obtener(Long id);

    List<VentaResponse> listarDelDia(LocalDate fecha);

    VentaResponse anular(Long id, AnularVentaRequest request);

    ResumenDiaResponse resumenDelDia(LocalDate fecha);
}
