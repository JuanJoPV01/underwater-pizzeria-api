package co.labahia.api.repository;

import co.labahia.api.domain.model.MovimientoInventario;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {

    List<MovimientoInventario> findByInsumoIdOrderByFechaDescIdDesc(Long insumoId);
}
