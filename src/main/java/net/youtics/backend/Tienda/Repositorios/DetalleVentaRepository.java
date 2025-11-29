package net.youtics.backend.Tienda.Repositorios;

import net.youtics.backend.Tienda.Modelo.DetalleVenta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface DetalleVentaRepository extends JpaRepository<DetalleVenta, Long> {

    @Query("SELECT SUM(d.cantidad) FROM DetalleVenta d")
    Integer obtenerTotalProductosVendidos();
}
