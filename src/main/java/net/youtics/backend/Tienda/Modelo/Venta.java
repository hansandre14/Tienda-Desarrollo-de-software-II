package net.youtics.backend.Tienda.Modelo;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "venta")
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long clienteId;

    private LocalDateTime fecha;

    private Double total;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL)
    private List<DetalleVenta> detalles;

    public Venta() {}

    public Venta(Long clienteId, LocalDateTime fecha, Double total, List<DetalleVenta> detalles) {
        this.clienteId = clienteId;
        this.fecha = fecha;
        this.total = total;
        this.detalles = detalles;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public Long getClienteId() { return clienteId; }

    public void setClienteId(Long clienteId) { this.clienteId = clienteId; }

    public LocalDateTime getFecha() { return fecha; }

    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public Double getTotal() { return total; }

    public void setTotal(Double total) { this.total = total; }

    public List<DetalleVenta> getDetalles() { return detalles; }

    public void setDetalles(List<DetalleVenta> detalles) { this.detalles = detalles; }
}
