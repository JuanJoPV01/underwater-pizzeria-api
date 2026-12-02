package co.labahia.api.domain.model;

import co.labahia.api.domain.exception.ReglaNegocioException;
import co.labahia.api.domain.exception.StockInsuficienteException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Insumo del inventario (harina, queso, salsa, cajas...). La cantidad se guarda en la unidad base.
 *
 * <p>Las reglas que cambian el stock viven aquí (RN-01: el stock nunca es negativo),
 * así ningún servicio puede dejar el inventario en un estado inválido.
 */
@Entity
@Table(name = "insumos")
public class Insumo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String nombre;

    @Column(nullable = false, length = 40)
    private String categoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private UnidadMedida unidad;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidadActual = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal stockMinimo = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(nullable = false)
    private OffsetDateTime actualizadoEn = OffsetDateTime.now();

    protected Insumo() {
        // requerido por JPA
    }

    public Insumo(String nombre, String categoria, UnidadMedida unidad, BigDecimal stockMinimo) {
        this.nombre = nombre.trim();
        this.categoria = categoria.trim();
        this.unidad = unidad;
        this.stockMinimo = noNegativo(stockMinimo, "El stock mínimo");
    }

    /** RN-08: una entrada de mercancía debe ser mayor que cero. */
    public BigDecimal ingresar(BigDecimal cantidad) {
        if (cantidad == null || cantidad.signum() <= 0) {
            throw new ReglaNegocioException("La cantidad que ingresa debe ser mayor que cero.");
        }
        cantidadActual = cantidadActual.add(cantidad);
        actualizadoEn = OffsetDateTime.now();
        return cantidadActual;
    }

    /** RN-01 / RN-02: no se puede descontar más de lo que hay. */
    public BigDecimal descontar(BigDecimal cantidad) {
        if (cantidad == null || cantidad.signum() <= 0) {
            throw new ReglaNegocioException("La cantidad a descontar debe ser mayor que cero.");
        }
        if (!alcanzaPara(cantidad)) {
            throw new StockInsuficienteException("Stock insuficiente de " + nombre + ": hay "
                    + cantidadActual.stripTrailingZeros().toPlainString() + " y se necesitan "
                    + cantidad.stripTrailingZeros().toPlainString() + " (" + unidad + ").");
        }
        cantidadActual = cantidadActual.subtract(cantidad);
        actualizadoEn = OffsetDateTime.now();
        return cantidadActual;
    }

    /** Ajuste por conteo físico: fija la cantidad real (no negativa). */
    public BigDecimal ajustarA(BigDecimal cantidadReal) {
        cantidadActual = noNegativo(cantidadReal, "La cantidad contada");
        actualizadoEn = OffsetDateTime.now();
        return cantidadActual;
    }

    public boolean alcanzaPara(BigDecimal cantidad) {
        return cantidadActual.compareTo(cantidad) >= 0;
    }

    /** RN-04: está en alerta cuando la cantidad llega al mínimo o baja de él. */
    public boolean enAlerta() {
        return cantidadActual.compareTo(stockMinimo) <= 0;
    }

    public void actualizarDatos(String nombre, String categoria, BigDecimal stockMinimo) {
        this.nombre = nombre.trim();
        this.categoria = categoria.trim();
        this.stockMinimo = noNegativo(stockMinimo, "El stock mínimo");
        this.actualizadoEn = OffsetDateTime.now();
    }

    public void desactivar() {
        this.activo = false;
    }

    private static BigDecimal noNegativo(BigDecimal valor, String campo) {
        if (valor == null || valor.signum() < 0) {
            throw new ReglaNegocioException(campo + " no puede ser negativo.");
        }
        return valor;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public UnidadMedida getUnidad() { return unidad; }
    public BigDecimal getCantidadActual() { return cantidadActual; }
    public BigDecimal getStockMinimo() { return stockMinimo; }
    public boolean isActivo() { return activo; }
    public OffsetDateTime getActualizadoEn() { return actualizadoEn; }
}
