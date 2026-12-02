package co.labahia.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.labahia.api.domain.exception.RecursoDuplicadoException;
import co.labahia.api.domain.exception.RecursoNoEncontradoException;
import co.labahia.api.domain.exception.ReglaNegocioException;
import co.labahia.api.domain.model.Insumo;
import co.labahia.api.domain.model.LineaReceta;
import co.labahia.api.domain.model.Producto;
import co.labahia.api.domain.model.UnidadMedida;
import co.labahia.api.dto.ProductoDtos.CrearProductoRequest;
import co.labahia.api.dto.ProductoDtos.DisponibilidadResponse;
import co.labahia.api.dto.ProductoDtos.LineaRecetaRequest;
import co.labahia.api.dto.ProductoDtos.ProductoResponse;
import co.labahia.api.repository.InsumoRepository;
import co.labahia.api.repository.ProductoRepository;
import co.labahia.api.service.impl.ProductoServiceImpl;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/** Pruebas unitarias de productos y recetas con repositorios simulados. */
@ExtendWith(MockitoExtension.class)
class ProductoServiceImplTest {

    @Mock ProductoRepository productos;
    @Mock InsumoRepository insumos;
    @InjectMocks ProductoServiceImpl servicio;

    Insumo harina;
    Insumo queso;

    private static Insumo insumo(long id, String nombre, int cantidad) {
        Insumo i = new Insumo(nombre, "Secos", UnidadMedida.GRAMO, BigDecimal.ZERO);
        ReflectionTestUtils.setField(i, "id", id);
        if (cantidad > 0) {
            i.ingresar(BigDecimal.valueOf(cantidad));
        }
        return i;
    }

    @BeforeEach
    void preparar() {
        harina = insumo(1L, "Harina de trigo", 2500);   // alcanza para 10 pizzas de 250 g
        queso = insumo(2L, "Queso mozzarella", 600);    // alcanza para 4 pizzas de 150 g
    }

    private CrearProductoRequest pizza(LineaRecetaRequest... receta) {
        return new CrearProductoRequest("Pizza de queso", "Pizzas", BigDecimal.valueOf(28000), List.of(receta));
    }

    @Test
    @DisplayName("Crear: un producto con receta válida se guarda con todas sus líneas")
    void crea() {
        when(insumos.findById(1L)).thenReturn(Optional.of(harina));
        when(insumos.findById(2L)).thenReturn(Optional.of(queso));
        when(productos.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoResponse r = servicio.crear(pizza(new LineaRecetaRequest(1L, BigDecimal.valueOf(250)),
                new LineaRecetaRequest(2L, BigDecimal.valueOf(150))));

        assertThat(r.receta()).hasSize(2);
        assertThat(r.receta()).extracting("insumo").containsExactly("Harina de trigo", "Queso mozzarella");
    }

    @Test
    @DisplayName("RN-06: no se permiten dos productos con el mismo nombre")
    void duplicado() {
        when(productos.existsByNombreIgnoreCase("Pizza de queso")).thenReturn(true);

        assertThatThrownBy(() -> servicio.crear(pizza(new LineaRecetaRequest(1L, BigDecimal.TEN))))
                .isInstanceOf(RecursoDuplicadoException.class);
        verify(productos, never()).save(any());
    }

    @Test
    @DisplayName("404: una receta con un insumo que no existe se rechaza")
    void insumoInexistente() {
        when(insumos.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.crear(pizza(new LineaRecetaRequest(9L, BigDecimal.TEN))))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Receta: no puede repetir el mismo insumo")
    void insumoRepetido() {
        when(insumos.findById(1L)).thenReturn(Optional.of(harina));

        assertThatThrownBy(() -> servicio.crear(pizza(new LineaRecetaRequest(1L, BigDecimal.TEN),
                new LineaRecetaRequest(1L, BigDecimal.ONE)))).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    @DisplayName("RN-09: la disponibilidad es el mínimo entre insumos y se informa el insumo limitante")
    void disponibilidad() {
        Producto p = new Producto("Pizza de queso", "Pizzas", BigDecimal.valueOf(28000));
        p.definirReceta(List.of(new LineaReceta(harina, BigDecimal.valueOf(250)), new LineaReceta(queso, BigDecimal.valueOf(150))));
        when(productos.findById(5L)).thenReturn(Optional.of(p));

        DisponibilidadResponse r = servicio.disponibilidad(5L);

        assertThat(r.unidadesPosibles()).isEqualTo(4);
        assertThat(r.insumoLimitante()).isEqualTo("Queso mozzarella");
    }

    @Test
    @DisplayName("RN-09: si un insumo de la receta está en cero, la disponibilidad es cero")
    void disponibilidadCero() {
        Insumo caja = insumo(3L, "Caja pizza mediana", 0);
        Producto p = new Producto("Pizza de queso", "Pizzas", BigDecimal.valueOf(28000));
        p.definirReceta(List.of(new LineaReceta(harina, BigDecimal.valueOf(250)), new LineaReceta(caja, BigDecimal.ONE)));
        when(productos.findById(5L)).thenReturn(Optional.of(p));

        assertThat(servicio.disponibilidad(5L).unidadesPosibles()).isZero();
    }

    @Test
    @DisplayName("Desactivar: es un borrado lógico, las ventas pasadas no se pierden")
    void desactivar() {
        Producto p = new Producto("Gaseosa", "Bebidas", BigDecimal.valueOf(4000));
        when(productos.findById(6L)).thenReturn(Optional.of(p));

        servicio.desactivar(6L);

        assertThat(p.isActivo()).isFalse();
    }
}
