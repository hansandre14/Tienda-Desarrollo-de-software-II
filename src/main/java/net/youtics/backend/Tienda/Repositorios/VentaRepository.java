package net.youtics.backend.Tienda.Repositorios;

import net.youtics.backend.Tienda.Modelo.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Long> {

    @Query("SELECT SUM(v.total) FROM Venta v")
    Double obtenerGananciasTotales();
    List<Venta> findByClienteId(Long clienteId);
    List<Venta> findByClienteIdOrderByFechaDesc(Long clienteId);

}
