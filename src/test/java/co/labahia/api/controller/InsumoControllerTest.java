package co.labahia.api.controller;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.labahia.api.domain.exception.RecursoNoEncontradoException;
import co.labahia.api.domain.model.UnidadMedida;
import co.labahia.api.dto.InsumoDtos.InsumoResponse;
import co.labahia.api.service.InsumoService;
import co.labahia.api.service.InventarioService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Pruebas de la capa web de insumos con MockMvc: solo se carga el controlador y los servicios son simulados. */
@WebMvcTest(InsumoController.class)
class InsumoControllerTest {

    @Autowired MockMvc mvc;
    @MockBean InsumoService insumoService;
    @MockBean InventarioService inventarioService;

    @Test
    @DisplayName("201: POST /insumos válido responde Created con la ubicación del recurso")
    void crea() throws Exception {
        when(insumoService.crear(any())).thenReturn(new InsumoResponse(1L, "Queso mozzarella", "Lácteos", UnidadMedida.GRAMO,
                BigDecimal.valueOf(5000), BigDecimal.valueOf(2000), false, true, OffsetDateTime.now()));

        mvc.perform(post("/api/v1/insumos").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Queso mozzarella","categoria":"Lácteos","unidad":"GRAMO","cantidadInicial":5000,"stockMinimo":2000}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/insumos/1"))
                .andExpect(jsonPath("$.nombre").value("Queso mozzarella"));
    }

    @Test
    @DisplayName("400: POST /insumos con nombre vacío responde Bad Request con el detalle del campo")
    void validacion() throws Exception {
        mvc.perform(post("/api/v1/insumos").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"","categoria":"Lácteos","unidad":"GRAMO","cantidadInicial":0,"stockMinimo":0}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles[0]").value(startsWith("nombre")));
    }

    @Test
    @DisplayName("404: GET /insumos/{id} inexistente responde con el formato de error único")
    void noEncontrado() throws Exception {
        when(insumoService.obtener(99L)).thenThrow(new RecursoNoEncontradoException("Insumo", 99L));

        mvc.perform(get("/api/v1/insumos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Insumo con id 99 no existe."))
                .andExpect(jsonPath("$.ruta").value("/api/v1/insumos/99"));
    }
}
