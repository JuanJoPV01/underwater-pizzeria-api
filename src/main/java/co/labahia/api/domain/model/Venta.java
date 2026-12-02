package co.labahia.api.domain.model;

import co.labahia.api.domain.exception.ReglaNegocioException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Venta registrada en caja. Al confirmarse descuenta inventario; al anularse lo devuelve. */
@Entity
@Table(name = "ventas")
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private OffsetDateTime fecha = OffsetDateTime.now();

    @Column(nullable = false, length = 80)
    private String cajero;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoVenta estado = EstadoVenta.CONFIRMADA;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(length = 200)
    private String motivoAnulacion;

    private OffsetDateTime anuladaEn;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<DetalleVenta> detalles = new ArrayList<>();

    protected Venta() {
    }

    public Venta(String cajero) {
        if (cajero == null || cajero.isBlank()) {
            throw new ReglaNegocioException("La venta debe indicar el cajero.");
        }
        this.cajero = cajero.trim();
    }

    public void agregarDetalle(Producto producto, int cantidad) {
        if (cantidad <= 0) {
            throw new ReglaNegocioException("La cantidad vendida debe ser mayor que cero.");
        }
        DetalleVenta detalle = new DetalleVenta(this, producto, cantidad);
        detalles.add(detalle);
        total = total.add(detalle.getSubtotal());
    }

    /** RN-03: solo se anula una venta confirmada, una sola vez y con motivo. */
    public void anular(String motivo) {
        if (estado == EstadoVenta.ANULADA) {
            throw new ReglaNegocioException("La venta " + id + " ya estaba anulada.");
        }
        if (motivo == null || motivo.trim().length() < 5) {
            throw new ReglaNegocioException("Para anular una venta escriba un motivo (mínimo 5 caracteres).");
        }
        estado = EstadoVenta.ANULADA;
        motivoAnulacion = motivo.trim();
        anuladaEn = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public OffsetDateTime getFecha() { return fecha; }
    public String getCajero() { return cajero; }
    public EstadoVenta getEstado() { return estado; }
    public BigDecimal getTotal() { return total; }
    public String getMotivoAnulacion() { return motivoAnulacion; }
    public OffsetDateTime getAnuladaEn() { return anuladaEn; }
    public List<DetalleVenta> getDetalles() { return Collections.unmodifiableList(detalles); }
}
