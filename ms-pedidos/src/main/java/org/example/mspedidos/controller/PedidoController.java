package org.example.mspedidos.controller;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.example.mspedidos.dto.ProductoDto;
import org.example.mspedidos.entity.DetallePedido;
import org.example.mspedidos.entity.Pedido;
import org.example.mspedidos.feign.ProductoFeignClient;
import org.example.mspedidos.repository.PedidoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/pedido")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoRepository pedidoRepository;
    private final ProductoFeignClient productoFeignClient;

    @GetMapping
    public ResponseEntity<List<Pedido>> listar() {
        return ResponseEntity.ok(pedidoRepository.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> buscar(@PathVariable Integer id) {
        return pedidoRepository.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("El pedido con ID " + id + " no existe."));
    }

    @PostMapping
    public ResponseEntity<?> registrarVenta(@RequestBody Pedido pedido) {
        if (pedido.getCliente() == null || pedido.getCliente().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("El nombre del cliente es obligatorio.");
        }
        if (pedido.getDetalles() == null || pedido.getDetalles().isEmpty()) {
            return ResponseEntity.badRequest().body("El pedido debe tener al menos un producto.");
        }

        double totalPedido = 0.0;

        // 1. Validar existencia, stock y calcular precios reales antes de descontar
        for (DetallePedido item : pedido.getDetalles()) {
            if (item.getProductoId() == null || item.getCantidad() == null || item.getCantidad() <= 0) {
                return ResponseEntity.badRequest().body("Cada detalle debe indicar productoId y una cantidad mayor a 0.");
            }
            try {
                ProductoDto prod = productoFeignClient.buscarPorId(item.getProductoId());
                if (prod.getStock() < item.getCantidad()) {
                    return ResponseEntity.badRequest()
                            .body("Stock insuficiente para '" + prod.getNombre() + "'. Disponible: " + prod.getStock());
                }
                item.setNombreProducto(prod.getNombre());
                item.setPrecioUnitario(prod.getPrecio());
                item.setSubtotal(prod.getPrecio() * item.getCantidad());
                totalPedido += item.getSubtotal();
            } catch (FeignException.NotFound e) {
                return ResponseEntity.badRequest()
                        .body("El producto con ID " + item.getProductoId() + " no existe.");
            } catch (Exception e) {
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body("No se pudo conectar con ms-productos.");
            }
        }

        // 2. Descontar stock en ms-productos
        for (DetallePedido item : pedido.getDetalles()) {
            productoFeignClient.descontarStock(item.getProductoId(), item.getCantidad());
        }

        // 3. Guardar el pedido completo en MySQL
        pedido.setFecha(LocalDateTime.now());
        pedido.setTotal(totalPedido);
        Pedido guardado = pedidoRepository.save(pedido);

        return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
    }
}
