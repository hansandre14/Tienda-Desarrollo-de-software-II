package net.youtics.backend.Tienda.Controladores;

import net.youtics.backend.Tienda.Modelo.Categoria;
import net.youtics.backend.Tienda.Modelo.Producto;
import net.youtics.backend.Tienda.Repositorios.CategoriaRepository;
import net.youtics.backend.Tienda.Repositorios.ProductoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/productos")
@CrossOrigin(origins = "*")
public class ProductoController {

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    /** Listar todos los productos */
    @GetMapping
    public List<Producto> listar() {
        return productoRepository.findAll();
    }

    /** Obtener producto por ID */
    @GetMapping("/{id}")
    public Optional<Producto> obtenerPorId(@PathVariable Long id) {
        return productoRepository.findById(id);
    }

    /** Eliminar producto */
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        productoRepository.deleteById(id);
    }

    /** Obtener imagen de producto */
    @GetMapping("/imagenes/{id}")
    public ResponseEntity<byte[]> obtenerImagen(@PathVariable Long id) {
        Producto p = productoRepository.findById(id).orElse(null);
        if (p == null || p.getImagen() == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "image/jpeg")
                .body(p.getImagen());
    }

    /** Guardar producto (crear) */
    @PostMapping("/guardar")
    public ResponseEntity<?> guardarProducto(
            @RequestParam("nombre") String nombre,
            @RequestParam("precio") Double precio,
            @RequestParam("stock") Integer stock,
            @RequestParam("categoria_id") Long categoriaId,
            @RequestParam(value = "imagen", required = false) MultipartFile imagen
    ) {
        try {
            Categoria categoria = categoriaRepository.findById(categoriaId)
                    .orElseThrow(() -> new RuntimeException("Categoría no encontrada"));

            Producto p = new Producto();
            p.setNombre(nombre);
            p.setPrecio(precio);
            p.setStock(stock);
            p.setCategoria(categoria);

            if (imagen != null && !imagen.isEmpty()) {
                p.setImagen(imagen.getBytes());
            }

            productoRepository.save(p);
            return ResponseEntity.ok("Producto guardado con éxito");

        } catch (IOException e) {
            return ResponseEntity.badRequest().body(" Error al procesar la imagen: " + e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /** Actualizar producto */
    @PostMapping("/actualizar/{id}")
    public ResponseEntity<?> actualizarProducto(
            @PathVariable Long id,
            @RequestParam("nombre") String nombre,
            @RequestParam("precio") Double precio,
            @RequestParam("stock") Integer stock,
            @RequestParam("categoria_id") Long categoriaId,
            @RequestParam(value = "imagen", required = false) MultipartFile imagen
    ) {
        try {
            Producto p = productoRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

            Categoria categoria = categoriaRepository.findById(categoriaId)
                    .orElseThrow(() -> new RuntimeException("Categoría no encontrada"));

            p.setNombre(nombre);
            p.setPrecio(precio);
            p.setStock(stock);
            p.setCategoria(categoria);

            if (imagen != null && !imagen.isEmpty()) {
                p.setImagen(imagen.getBytes());
            }

            productoRepository.save(p);
            return ResponseEntity.ok("Producto actualizado con éxito");

        } catch (IOException e) {
            return ResponseEntity.badRequest().body(" Error al procesar la imagen: " + e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body( e.getMessage());
        }
    }

    /** Listar productos por categoría */
    @GetMapping("/categoria/{id}")
    public List<Producto> listarPorCategoria(@PathVariable Long id) {
        return productoRepository.findByCategoriaId(id);
    }

}
