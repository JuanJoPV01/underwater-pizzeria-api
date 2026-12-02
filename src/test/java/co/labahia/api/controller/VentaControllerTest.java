package co.labahia.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.labahia.api.dto.VentaDtos.DetalleVentaResponse;
import co.labahia.api.dto.VentaDtos.VentaResponse;
import co.labahia.api.service.VentaService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Pruebas de la capa web de ventas con MockMvc. */
@WebMvcTest(VentaController.class)
class VentaControllerTest {

    @Autowired MockMvc mvc;
    @MockBean VentaService ventaService;

    @Test
    @DisplayName("201: POST /ventas válido responde Created con el total")
    void registra() throws Exception {
        when(ventaService.registrar(any())).thenReturn(new VentaResponse(1L, OffsetDateTime.now(), "Caja 1 - Laura", "CONFIRMADA",
                BigDecimal.valueOf(64000), null, List.of(new DetalleVentaResponse(1L, "Pizza Hawaiana mediana", 2,
                        BigDecimal.valueOf(32000), BigDecimal.valueOf(64000)))));

        mvc.perform(post("/api/v1/ventas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cajero\":\"Caja 1 - Laura\",\"items\":[{\"productoId\":1,\"cantidad\":2}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(64000))
                .andExpect(jsonPath("$.estado").value("CONFIRMADA"));
    }

    @Test
    @DisplayName("400: POST /ventas sin productos responde Bad Request")
    void sinItems() throws Exception {
        mvc.perform(post("/api/v1/ventas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cajero\":\"Caja 1\",\"items\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("400: anular con un motivo de menos de 5 caracteres responde Bad Request")
    void motivoCorto() throws Exception {
        mvc.perform(post("/api/v1/ventas/1/anulacion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"no\"}"))
                .andExpect(status().isBadRequest());
    }
}
