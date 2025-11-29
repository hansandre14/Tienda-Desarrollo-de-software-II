package net.youtics.backend.Tienda.Repositorios;

import org.springframework.data.jpa.repository.JpaRepository;
import net.youtics.backend.Tienda.Modelo.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
}
