package co.labahia.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.labahia.api.domain.exception.RecursoDuplicadoException;
import co.labahia.api.domain.exception.RecursoNoEncontradoException;
import co.labahia.api.domain.model.Insumo;
import co.labahia.api.domain.model.MovimientoInventario;
import co.labahia.api.domain.model.TipoMovimiento;
import co.labahia.api.domain.model.UnidadMedida;
import co.labahia.api.dto.InsumoDtos.CrearInsumoRequest;
import co.labahia.api.dto.InsumoDtos.InsumoResponse;
import co.labahia.api.repository.InsumoRepository;
import co.labahia.api.repository.MovimientoInventarioRepository;
import co.labahia.api.service.impl.InsumoServiceImpl;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Pruebas unitarias del catálogo de insumos: los repositorios son dobles de prueba (Mockito). */
@ExtendWith(MockitoExtension.class)
class InsumoServiceImplTest {

    @Mock InsumoRepository insumos;
    @Mock MovimientoInventarioRepository movimientos;
    @InjectMocks InsumoServiceImpl servicio;

    @Test
    @DisplayName("Crear: un insumo con cantidad inicial se guarda y deja un movimiento INICIAL en el kardex")
    void creaConMovimientoInicial() {
        when(insumos.existsByNombreIgnoreCase("Harina de trigo")).thenReturn(false);

        InsumoResponse r = servicio.crear(new CrearInsumoRequest("Harina de trigo", "Secos", UnidadMedida.GRAMO,
                BigDecimal.valueOf(25000), BigDecimal.valueOf(5000)));

        assertThat(r.cantidadActual()).isEqualByComparingTo("25000");
        assertThat(r.enAlerta()).isFalse();
        verify(insumos).save(any(Insumo.class));
        ArgumentCaptor<MovimientoInventario> mov = ArgumentCaptor.forClass(MovimientoInventario.class);
        verify(movimientos).save(mov.capture());
        assertThat(mov.getValue().getTipo()).isEqualTo(TipoMovimiento.INICIAL);
    }

    @Test
    @DisplayName("RN-06: no se permiten dos insumos con el mismo nombre")
    void nombreDuplicado() {
        when(insumos.existsByNombreIgnoreCase("Queso")).thenReturn(true);

        assertThatThrownBy(() -> servicio.crear(new CrearInsumoRequest("Queso", "Lácteos", UnidadMedida.GRAMO,
                BigDecimal.ZERO, BigDecimal.ZERO))).isInstanceOf(RecursoDuplicadoException.class);
        verify(insumos, never()).save(any());
    }

    @Test
    @DisplayName("404: consultar un insumo inexistente lanza RecursoNoEncontradoException")
    void inexistente() {
        when(insumos.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtener(7L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Desactivar: es un borrado lógico (activo = false), el historial no se pierde")
    void desactivar() {
        Insumo sal = new Insumo("Sal", "Secos", UnidadMedida.GRAMO, BigDecimal.ZERO);
        when(insumos.findById(3L)).thenReturn(Optional.of(sal));

        servicio.desactivar(3L);

        assertThat(sal.isActivo()).isFalse();
    }
}
