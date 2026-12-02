package co.labahia.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.labahia.api.dto.ProductoDtos.DisponibilidadResponse;
import co.labahia.api.dto.ProductoDtos.LineaRecetaResponse;
import co.labahia.api.dto.ProductoDtos.ProductoResponse;
import co.labahia.api.service.ProductoService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Pruebas de la capa web de productos con MockMvc. */
@WebMvcTest(ProductoController.class)
class ProductoControllerTest {

    @Autowired MockMvc mvc;
    @MockBean ProductoService productoService;

    @Test
    @DisplayName("201: POST /productos con receta válida responde Created")
    void crea() throws Exception {
        when(productoService.crear(any())).thenReturn(new ProductoResponse(1L, "Pizza Hawaiana mediana", "Pizzas",
                BigDecimal.valueOf(32000), true, List.of(new LineaRecetaResponse(2L, "Queso mozzarella", "GRAMO", BigDecimal.valueOf(150)))));

        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Pizza Hawaiana mediana","categoria":"Pizzas","precio":32000,
                         "receta":[{"insumoId":2,"cantidadPorUnidad":150}]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.receta[0].insumo").value("Queso mozzarella"));
    }

    @Test
    @DisplayName("400: POST /productos con la receta vacía responde Bad Request")
    void recetaVacia() throws Exception {
        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Pizza","categoria":"Pizzas","precio":32000,"receta":[]}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("200: GET /productos/{id}/disponibilidad devuelve unidades e insumo limitante")
    void disponibilidad() throws Exception {
        when(productoService.disponibilidad(1L)).thenReturn(new DisponibilidadResponse(1L, "Pizza Hawaiana mediana", 4, "Queso mozzarella"));

        mvc.perform(get("/api/v1/productos/1/disponibilidad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unidadesPosibles").value(4))
                .andExpect(jsonPath("$.insumoLimitante").value("Queso mozzarella"));
    }
}
