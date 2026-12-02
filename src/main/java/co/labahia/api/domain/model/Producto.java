package co.labahia.api.domain.model;

import co.labahia.api.domain.exception.ReglaNegocioException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Producto del menú (pizza, gaseosa...). Su receta dice cuánto de cada insumo consume una unidad vendida. */
@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String nombre;

    @Column(nullable = false, length = 40)
    private String categoria;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precio;

    @Column(nullable = false)
    private boolean activo = true;

    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<LineaReceta> receta = new ArrayList<>();

    protected Producto() {
    }

    public Producto(String nombre, String categoria, BigDecimal precio) {
        this.nombre = nombre.trim();
        this.categoria = categoria.trim();
        this.precio = precioValido(precio);
    }

    /** Reemplaza la receta completa. RN-05: un producto sin receta no se puede vender. */
    public void definirReceta(List<LineaReceta> lineas) {
        long distintos = lineas.stream().map(l -> l.getInsumo().getId()).distinct().count();
        if (distintos != lineas.size()) {
            throw new ReglaNegocioException("La receta no puede repetir un insumo.");
        }
        // Se actualizan en su lugar las líneas de insumos que siguen en la receta: así no se viola la
        // restricción única (producto, insumo) cuando JPA inserta antes de borrar.
        receta.removeIf(actual -> lineas.stream().noneMatch(l -> mismoInsumo(l, actual)));
        for (LineaReceta nueva : lineas) {
            receta.stream().filter(actual -> mismoInsumo(nueva, actual)).findFirst().ifPresentOrElse(
                    actual -> actual.cambiarCantidad(nueva.getCantidadPorUnidad()),
                    () -> {
                        nueva.asignarProducto(this);
                        receta.add(nueva);
                    });
        }
    }

    private static boolean mismoInsumo(LineaReceta a, LineaReceta b) {
        return a.getInsumo() == b.getInsumo()
                || (a.getInsumo().getId() != null && a.getInsumo().getId().equals(b.getInsumo().getId()));
    }

    public void verificarVendible() {
        if (!activo) {
            throw new ReglaNegocioException("El producto " + nombre + " está inactivo.");
        }
        if (receta.isEmpty()) {
            throw new ReglaNegocioException("El producto " + nombre + " no tiene receta y no se puede vender.");
        }
    }

    public void actualizarDatos(String nombre, String categoria, BigDecimal precio) {
        this.nombre = nombre.trim();
        this.categoria = categoria.trim();
        this.precio = precioValido(precio);
    }

    public void desactivar() {
        this.activo = false;
    }

    private static BigDecimal precioValido(BigDecimal precio) {
        if (precio == null || precio.signum() <= 0) {
            throw new ReglaNegocioException("El precio debe ser mayor que cero.");
        }
        return precio;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public BigDecimal getPrecio() { return precio; }
    public boolean isActivo() { return activo; }
    public List<LineaReceta> getReceta() { return Collections.unmodifiableList(receta); }
}
