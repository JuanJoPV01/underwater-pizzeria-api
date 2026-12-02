package co.labahia.api.repository;

import co.labahia.api.domain.model.EstadoVenta;
import co.labahia.api.domain.model.Venta;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    List<Venta> findByFechaBetweenOrderByFechaDesc(OffsetDateTime desde, OffsetDateTime hasta);

    List<Venta> findByFechaBetweenAndEstado(OffsetDateTime desde, OffsetDateTime hasta, EstadoVenta estado);
}
