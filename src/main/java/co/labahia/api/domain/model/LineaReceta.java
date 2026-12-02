package co.labahia.api.domain.model;

import co.labahia.api.domain.exception.ReglaNegocioException;
import jakarta.persistence.*;
import java.math.BigDecimal;

/** Cuánto de un insumo consume UNA unidad del producto (ej.: Pizza Hawaiana usa 150 g de queso). */
@Entity
@Table(name = "lineas_receta", uniqueConstraints = @UniqueConstraint(columnNames = {"producto_id", "insumo_id"}))
public class LineaReceta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "insumo_id")
    private Insumo insumo;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidadPorUnidad;

    protected LineaReceta() {
    }

    public LineaReceta(Insumo insumo, BigDecimal cantidadPorUnidad) {
        if (cantidadPorUnidad == null || cantidadPorUnidad.signum() <= 0) {
            throw new ReglaNegocioException("La cantidad de " + insumo.getNombre() + " en la receta debe ser mayor que cero.");
        }
        this.insumo = insumo;
        this.cantidadPorUnidad = cantidadPorUnidad;
    }

    void cambiarCantidad(BigDecimal nuevaCantidad) {
        if (nuevaCantidad == null || nuevaCantidad.signum() <= 0) {
            throw new ReglaNegocioException("La cantidad de " + insumo.getNombre() + " en la receta debe ser mayor que cero.");
        }
        this.cantidadPorUnidad = nuevaCantidad;
    }

    void asignarProducto(Producto producto) {
        this.producto = producto;
    }

    public Long getId() { return id; }
    public Producto getProducto() { return producto; }
    public Insumo getInsumo() { return insumo; }
    public BigDecimal getCantidadPorUnidad() { return cantidadPorUnidad; }
}
