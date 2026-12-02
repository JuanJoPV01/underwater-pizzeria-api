package co.labahia.api.repository;

import co.labahia.api.domain.model.Insumo;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InsumoRepository extends JpaRepository<Insumo, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    List<Insumo> findByActivoTrueOrderByNombre();

    @Query("select i from Insumo i where i.activo = true and i.cantidadActual <= i.stockMinimo order by i.nombre")
    List<Insumo> findEnAlerta();

    /** Bloqueo pesimista: dos cajas vendiendo a la vez no pueden descontar el mismo stock dos veces. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Insumo i where i.id = :id")
    Optional<Insumo> findByIdParaActualizar(@Param("id") Long id);
}
