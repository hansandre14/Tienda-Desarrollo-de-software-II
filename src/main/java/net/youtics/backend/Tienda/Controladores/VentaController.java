package net.youtics.backend.Tienda.Controladores;

import net.youtics.backend.Tienda.Modelo.Cliente;
import net.youtics.backend.Tienda.Modelo.DetalleVenta;
import net.youtics.backend.Tienda.Modelo.Producto;
import net.youtics.backend.Tienda.Modelo.Venta;
import net.youtics.backend.Tienda.Repositorios.ClienteRepository;
import net.youtics.backend.Tienda.Repositorios.DetalleVentaRepository;
import net.youtics.backend.Tienda.Repositorios.ProductoRepository;
import net.youtics.backend.Tienda.Repositorios.VentaRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/ventas")
@CrossOrigin(origins = "*")
public class VentaController {

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private DetalleVentaRepository detalleVentaRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    /** 🛒 Registrar una nueva venta */
    @PostMapping("/vender")
    public ResponseEntity<?> realizarVenta(@RequestBody Venta venta) {
        if (venta == null || venta.getDetalles() == null || venta.getDetalles().isEmpty()) {
            return ResponseEntity.badRequest().body("La venta debe incluir al menos un detalle.");
        }

        Venta nuevaVenta = new Venta();
        nuevaVenta.setClienteId(venta.getClienteId());
        nuevaVenta.setFecha(LocalDateTime.now());
        nuevaVenta.setTotal(0.0);

        List<DetalleVenta> detallesGuardados = new ArrayList<>();
        double total = 0;

        for (DetalleVenta detalle : venta.getDetalles()) {
            if (detalle == null || detalle.getProducto() == null || detalle.getProducto().getId() == null) {
                return ResponseEntity.badRequest().body("Detalle inválido: falta producto o id.");
            }

            Producto producto = productoRepository.findById(detalle.getProducto().getId())
                    .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

            if (producto.getStock() < detalle.getCantidad()) {
                return ResponseEntity.badRequest().body("Stock insuficiente para " + producto.getNombre());
            }

            producto.setStock(producto.getStock() - detalle.getCantidad());
            productoRepository.save(producto);

            detalle.setVenta(nuevaVenta);
            // usa precio del producto para subtotal
            double subtotal = (producto.getPrecio() != null ? producto.getPrecio() : 0.0) * (detalle.getCantidad() != null ? detalle.getCantidad() : 0);
            detalle.setSubtotal(subtotal);
            detallesGuardados.add(detalle);
            total += subtotal;
        }

        nuevaVenta.setTotal(total);
        // guardar venta primero para generar id (si es necesario)
        Venta ventaGuardada = ventaRepository.save(nuevaVenta);

        // guardar detalles asociados a la venta guardada
        for (DetalleVenta d : detallesGuardados) {
            d.setVenta(ventaGuardada);
            detalleVentaRepository.save(d);
        }

        return ResponseEntity.ok("Venta registrada con éxito. Total: " + total);
    }

    /** 📊 Estadísticas globales del sistema */
    @GetMapping("/estadisticas")
    public ResponseEntity<?> obtenerEstadisticas() {
        Double gananciasTotales = null;
        Integer productosVendidos = null;
        try {
            gananciasTotales = ventaRepository.obtenerGananciasTotales();
        } catch (Exception ignored) {}
        try {
            productosVendidos = detalleVentaRepository.obtenerTotalProductosVendidos();
        } catch (Exception ignored) {}

        if (gananciasTotales == null) gananciasTotales = 0.0;
        if (productosVendidos == null) productosVendidos = 0;

        return ResponseEntity.ok(new EstadisticaResponse(productosVendidos, gananciasTotales));
    }

    /** 📈 Estadísticas personales del cliente logueado */
    @GetMapping("/estadisticas/{clienteId}")
    public ResponseEntity<?> obtenerEstadisticasPorCliente(@PathVariable Long clienteId) {
        List<Venta> ventasCliente = ventaRepository.findByClienteId(clienteId);
        if (ventasCliente == null) ventasCliente = Collections.emptyList();

        double gastoTotal = 0.0;
        int productosComprados = 0;

        for (Venta venta : ventasCliente) {
            gastoTotal += venta.getTotal() != null ? venta.getTotal() : 0.0;
            if (venta.getDetalles() != null) {
                for (DetalleVenta detalle : venta.getDetalles()) {
                    productosComprados += detalle.getCantidad() != null ? detalle.getCantidad() : 0;
                }
            }
        }

        EstadisticaResponse response = new EstadisticaResponse(productosComprados, gastoTotal);
        return ResponseEntity.ok(response);
    }

    /** 🧾 Historial completo de compras de un cliente */
    @GetMapping("/cliente/{clienteId}")
    public ResponseEntity<?> obtenerComprasPorCliente(@PathVariable Long clienteId) {
        List<Venta> ventas = ventaRepository.findByClienteId(clienteId);
        if (ventas == null) ventas = Collections.emptyList();

        // Convertimos a DTOs para evitar bucles y LazyInitializationException
        List<VentaDTO> lista = ventas.stream().map(this::convertirAVentaDTO).collect(Collectors.toList());

        return ResponseEntity.ok(lista);
    }

    /** 🛍️ Última compra realizada por el cliente */
    @GetMapping("/cliente/ultima/{clienteId}")
    public ResponseEntity<?> obtenerUltimaCompra(@PathVariable Long clienteId) {
        List<Venta> ventas = ventaRepository.findByClienteIdOrderByFechaDesc(clienteId);
        if (ventas == null || ventas.isEmpty()) {
            return ResponseEntity.ok().body(null);
        }
        Venta ultima = ventas.get(0);
        return ResponseEntity.ok(convertirAVentaDTO(ultima));
    }

    /** 🔄 Convertir entidad Venta a DTO limpio para evitar recursión */
    private VentaDTO convertirAVentaDTO(Venta v) {
        VentaDTO dto = new VentaDTO();
        dto.id = v.getId();
        dto.fecha = v.getFecha() != null ? v.getFecha().toString() : null;
        dto.total = v.getTotal() != null ? v.getTotal() : 0.0;

        if (v.getDetalles() == null) {
            dto.detalles = Collections.emptyList();
        } else {
            dto.detalles = v.getDetalles().stream().map(d -> {
                DetalleVentaDTO dd = new DetalleVentaDTO();
                dd.id = d.getId();
                dd.productoId = d.getProducto() != null ? d.getProducto().getId() : null;
                dd.productoNombre = d.getProducto() != null ? d.getProducto().getNombre() : "Desconocido";
                dd.cantidad = d.getCantidad() != null ? d.getCantidad() : 0;
                dd.subtotal = d.getSubtotal() != null ? d.getSubtotal() : 0.0;
                return dd;
            }).collect(Collectors.toList());
        }

        return dto;
    }

    /** 🔹 Clases auxiliares DTO (respuesta limpia) */
    static class DetalleVentaDTO {
        public Long id;
        public Long productoId;
        public String productoNombre;
        public Integer cantidad;
        public Double subtotal;
    }

    static class VentaDTO {
        public Long id;
        public String fecha;
        public Double total;
        public List<DetalleVentaDTO> detalles;
    }

    static class EstadisticaResponse {
        private Integer productosVendidos;
        private Double gananciasTotales;

        public EstadisticaResponse(Integer productosVendidos, Double gananciasTotales) {
            this.productosVendidos = productosVendidos;
            this.gananciasTotales = gananciasTotales;
        }

        public Integer getProductosVendidos() { return productosVendidos; }
        public Double getGananciasTotales() { return gananciasTotales; }
    }

    /** 🧾 Generar factura PDF (descargable) */
    @GetMapping(value = "/factura/{ventaId}", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> generarFactura(@PathVariable Long ventaId) {
        Venta venta = ventaRepository.findById(ventaId)
                .orElseThrow(() -> new RuntimeException("Venta no encontrada"));

        // Forzar carga de detalles si es necesario
        List<DetalleVenta> detalles = venta.getDetalles() != null ? venta.getDetalles() : Collections.emptyList();

        Cliente cliente = null;
        if (venta.getClienteId() != null) {
            cliente = clienteRepository.findById(venta.getClienteId()).orElse(null);
        }

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, out);
            document.open();

            // Encabezado
            Paragraph titulo = new Paragraph("Factura de Venta", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18));
            titulo.setAlignment(Element.ALIGN_CENTER);
            document.add(titulo);
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Fecha: " + (venta.getFecha() != null ? venta.getFecha().toString() : "")));
            if (cliente != null) {
                document.add(new Paragraph("Cliente: " + Optional.ofNullable(cliente.getNombre()).orElse("")));
                document.add(new Paragraph("Correo: " + Optional.ofNullable(cliente.getCorreo()).orElse("")));
                document.add(new Paragraph("DNI: " + Optional.ofNullable(cliente.getDni()).orElse("")));
            }
            document.add(new Paragraph(" "));

            // Tabla de productos
            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            PdfPCell h1 = new PdfPCell(new Phrase("Producto", FontFactory.getFont(FontFactory.HELVETICA_BOLD)));
            PdfPCell h2 = new PdfPCell(new Phrase("Cantidad", FontFactory.getFont(FontFactory.HELVETICA_BOLD)));
            PdfPCell h3 = new PdfPCell(new Phrase("Precio Unitario (c/IGV)", FontFactory.getFont(FontFactory.HELVETICA_BOLD)));
            PdfPCell h4 = new PdfPCell(new Phrase("Subtotal", FontFactory.getFont(FontFactory.HELVETICA_BOLD)));

            h1.setBackgroundColor(BaseColor.LIGHT_GRAY);
            h2.setBackgroundColor(BaseColor.LIGHT_GRAY);
            h3.setBackgroundColor(BaseColor.LIGHT_GRAY);
            h4.setBackgroundColor(BaseColor.LIGHT_GRAY);

            table.addCell(h1);
            table.addCell(h2);
            table.addCell(h3);
            table.addCell(h4);

            for (DetalleVenta det : detalles) {
                String nombreProd = det.getProducto() != null ? det.getProducto().getNombre() : "Desconocido";
                Double precioUnit = (det.getProducto() != null && det.getProducto().getPrecio() != null)
                        ? det.getProducto().getPrecio() : 0.0;
                Integer cantidad = det.getCantidad() != null ? det.getCantidad() : 0;
                Double subtotal = det.getSubtotal() != null ? det.getSubtotal() : precioUnit * cantidad;

                table.addCell(nombreProd);
                table.addCell(String.valueOf(cantidad));
                table.addCell(String.format("S/ %.2f", precioUnit));
                table.addCell(String.format("S/ %.2f", subtotal));
            }

            document.add(table);
            document.add(new Paragraph(" "));

            // Cálculos
            double totalVenta = venta.getTotal() != null
                    ? venta.getTotal()
                    : detalles.stream().mapToDouble(d -> d.getSubtotal() != null ? d.getSubtotal() : 0.0).sum();

            // Como el IGV ya está incluido, se desglosa
            double igv = totalVenta * 0.18 / 1.18;
            double gravadas = totalVenta - igv;

            document.add(new Paragraph("Gravadas: S/ " + String.format("%.2f", gravadas)));
            document.add(new Paragraph("IGV (18% incluido): S/ " + String.format("%.2f", igv)));
            document.add(new Paragraph("Importe Total: S/ " + String.format("%.2f", totalVenta)));

            document.close();

            byte[] pdfBytes = out.toByteArray();

            return ResponseEntity.ok()
                    .header("Content-Disposition", "attachment; filename=factura_" + ventaId + ".pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdfBytes);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(null);
        }
    }

}
