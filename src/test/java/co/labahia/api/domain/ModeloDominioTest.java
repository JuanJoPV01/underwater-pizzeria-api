package co.labahia.api.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.labahia.api.domain.exception.ReglaNegocioException;
import co.labahia.api.domain.exception.StockInsuficienteException;
import co.labahia.api.domain.model.EstadoVenta;
import co.labahia.api.domain.model.UnidadMedida;
import co.labahia.api.domain.model.Insumo;
import co.labahia.api.domain.model.LineaReceta;
import co.labahia.api.domain.model.Producto;
import co.labahia.api.domain.model.Venta;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de las reglas de negocio que viven en las entidades (sin Spring ni base de datos). */
class ModeloDominioTest {

    private static Insumo queso(int gramos) {
        Insumo q = new Insumo("Queso mozzarella", "Lácteos", UnidadMedida.GRAMO, BigDecimal.valueOf(2000));
        if (gramos > 0) {
            q.ingresar(BigDecimal.valueOf(gramos));
        }
        return q;
    }

    @Nested
    @DisplayName("Insumo")
    class InsumoTests {

        @Test
        @DisplayName("RN-08: una entrada suma al stock y debe ser mayor que cero")
        void entrada() {
            Insumo q = queso(1000);
            assertThat(q.ingresar(BigDecimal.valueOf(500))).isEqualByComparingTo("1500");
            assertThatThrownBy(() -> q.ingresar(BigDecimal.ZERO)).isInstanceOf(ReglaNegocioException.class);
            assertThatThrownBy(() -> q.ingresar(BigDecimal.valueOf(-5))).isInstanceOf(ReglaNegocioException.class);
        }

        @Test
        @DisplayName("RN-01: no se puede descontar más de lo que hay (el stock nunca queda negativo)")
        void noQuedaNegativo() {
            Insumo q = queso(100);
            assertThatThrownBy(() -> q.descontar(BigDecimal.valueOf(150)))
                    .isInstanceOf(StockInsuficienteException.class)
                    .hasMessageContaining("Queso mozzarella");
            assertThat(q.getCantidadActual()).isEqualByComparingTo("100");
            assertThat(q.descontar(BigDecimal.valueOf(100))).isEqualByComparingTo("0");
        }

        @Test
        @DisplayName("RN-04: alerta cuando la cantidad llega al stock mínimo")
        void alerta() {
            Insumo q = queso(3000);
            assertThat(q.enAlerta()).isFalse();
            q.descontar(BigDecimal.valueOf(1000));
            assertThat(q.enAlerta()).isTrue();
        }

        @Test
        @DisplayName("El ajuste por conteo no acepta cantidades negativas")
        void ajuste() {
            Insumo q = queso(500);
            assertThat(q.ajustarA(BigDecimal.valueOf(480))).isEqualByComparingTo("480");
            assertThatThrownBy(() -> q.ajustarA(BigDecimal.valueOf(-1))).isInstanceOf(ReglaNegocioException.class);
        }
    }

    @Nested
    @DisplayName("Producto y receta")
    class ProductoTests {

        @Test
        @DisplayName("RN-05: un producto sin receta no se puede vender")
        void sinReceta() {
            Producto p = new Producto("Pizza de prueba", "Pizzas", BigDecimal.valueOf(30000));
            assertThatThrownBy(p::verificarVendible).hasMessageContaining("no tiene receta");
        }

        @Test
        @DisplayName("El precio debe ser mayor que cero")
        void precio() {
            assertThatThrownBy(() -> new Producto("Pizza", "Pizzas", BigDecimal.ZERO))
                    .isInstanceOf(ReglaNegocioException.class);
        }

        @Test
        @DisplayName("Una línea de receta debe tener cantidad positiva")
        void lineaPositiva() {
            assertThatThrownBy(() -> new LineaReceta(queso(0), BigDecimal.ZERO)).isInstanceOf(ReglaNegocioException.class);
            Producto p = new Producto("Pizza", "Pizzas", BigDecimal.TEN);
            p.definirReceta(List.of(new LineaReceta(queso(0), BigDecimal.valueOf(150))));
            assertThat(p.getReceta()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Venta")
    class VentaTests {

        private Venta ventaDe2Pizzas() {
            Producto p = new Producto("Pizza Hawaiana", "Pizzas", BigDecimal.valueOf(32000));
            Venta v = new Venta("Caja 1");
            v.agregarDetalle(p, 2);
            return v;
        }

        @Test
        @DisplayName("El total es la suma de precio por cantidad")
        void total() {
            assertThat(ventaDe2Pizzas().getTotal()).isEqualByComparingTo("64000");
        }

        @Test
        @DisplayName("RN-03: se anula una sola vez y con un motivo de al menos 5 caracteres")
        void anular() {
            Venta v = ventaDe2Pizzas();
            assertThatThrownBy(() -> v.anular("no")).isInstanceOf(ReglaNegocioException.class);
            v.anular("El cliente canceló");
            assertThat(v.getEstado()).isEqualTo(EstadoVenta.ANULADA);
            assertThatThrownBy(() -> v.anular("Otra vez")).hasMessageContaining("ya estaba anulada");
        }

        @Test
        @DisplayName("No se puede vender una cantidad cero")
        void cantidadCero() {
            Venta v = new Venta("Caja 1");
            assertThatThrownBy(() -> v.agregarDetalle(new Producto("X", "Y", BigDecimal.ONE), 0))
                    .isInstanceOf(ReglaNegocioException.class);
        }
    }
}
