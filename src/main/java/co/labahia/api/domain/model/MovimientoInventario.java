package co.labahia.api.domain.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Kardex: cada cambio de stock deja un registro inmutable (RN-07, trazabilidad). */
@Entity
@Table(name = "movimientos_inventario", indexes = @Index(name = "idx_mov_insumo", columnList = "insumo_id, fecha"))
public class MovimientoInventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "insumo_id")
    private Insumo insumo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TipoMovimiento tipo;

    /** Positivo si entra, negativo si sale. */
    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal cantidad;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal saldo;

    @Column(nullable = false, length = 200)
    private String motivo;

    private Long ventaId;

    @Column(nullable = false)
    private OffsetDateTime fecha = OffsetDateTime.now();

    protected MovimientoInventario() {
    }

    public MovimientoInventario(Insumo insumo, TipoMovimiento tipo, BigDecimal cantidad, String motivo, Long ventaId) {
        this.insumo = insumo;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.saldo = insumo.getCantidadActual();
        this.motivo = motivo == null ? "" : motivo.trim();
        this.ventaId = ventaId;
    }

    public Long getId() { return id; }
    public Insumo getInsumo() { return insumo; }
    public TipoMovimiento getTipo() { return tipo; }
    public BigDecimal getCantidad() { return cantidad; }
    public BigDecimal getSaldo() { return saldo; }
    public String getMotivo() { return motivo; }
    public Long getVentaId() { return ventaId; }
    public OffsetDateTime getFecha() { return fecha; }
}
