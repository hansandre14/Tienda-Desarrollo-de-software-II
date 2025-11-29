package net.youtics.backend.Tienda.Repositorios;

import org.springframework.data.jpa.repository.JpaRepository;
import net.youtics.backend.Tienda.Modelo.Cliente;

import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    Optional<Cliente> findByDni(String dni);
    Cliente findByCorreoAndPassword(String correo, String password);
}
