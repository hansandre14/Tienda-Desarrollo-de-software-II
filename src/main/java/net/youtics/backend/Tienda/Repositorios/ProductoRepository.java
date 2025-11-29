package net.youtics.backend.Tienda.Repositorios;

import org.springframework.data.jpa.repository.JpaRepository;
import net.youtics.backend.Tienda.Modelo.Producto;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findByCategoriaId(Long categoriaId);
}
