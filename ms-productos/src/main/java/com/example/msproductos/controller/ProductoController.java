package com.example.msproductos.controller;

import com.example.msproductos.entity.Producto;
import com.example.msproductos.feign.CategoriaFeignClient;
import com.example.msproductos.service.ProductoService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/producto")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productoService;
    private final CategoriaFeignClient categoriaFeignClient;

    @GetMapping
    public ResponseEntity<List<Producto>> listar() {
        return ResponseEntity.ok(productoService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> buscar(@PathVariable Integer id) {
        return productoService.buscarPorId(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("El producto con ID " + id + " no existe."));
    }

    @GetMapping("/categoria/{categoriaId}")
    public ResponseEntity<List<Producto>> buscarPorCategoria(@PathVariable Integer categoriaId) {
        return ResponseEntity.ok(productoService.buscarPorCategoria(categoriaId));
    }

    @PostMapping
    public ResponseEntity<?> guardar(@RequestBody Producto producto) {
        ResponseEntity<?> errorValidacion = validarProducto(producto);
        if (errorValidacion != null) {
            return errorValidacion;
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(productoService.guardar(producto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id,
                                        @RequestBody Producto producto) {
        if (productoService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("El producto con ID " + id + " no existe.");
        }
        ResponseEntity<?> errorValidacion = validarProducto(producto);
        if (errorValidacion != null) {
            return errorValidacion;
        }
        return ResponseEntity.ok(productoService.actualizar(id, producto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Integer id) {
        if (productoService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("El producto con ID " + id + " no existe.");
        }
        productoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
    @PutMapping("/{id}/descontar-stock")
    public ResponseEntity<?> descontarStock(@PathVariable Integer id,
                                            @RequestParam Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            return ResponseEntity.badRequest().body("La cantidad a descontar debe ser mayor a 0.");
        }
        return productoService.buscarPorId(id)
                .<ResponseEntity<?>>map(producto -> {
                    if (producto.getStock() < cantidad) {
                        return ResponseEntity.badRequest()
                                .body("Stock insuficiente para '" + producto.getNombre() + "'. Disponible: " + producto.getStock());
                    }
                    producto.setStock(producto.getStock() - cantidad);
                    return ResponseEntity.ok(productoService.actualizar(id, producto));
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("El producto con ID " + id + " no existe."));
    }

    private ResponseEntity<?> validarProducto(Producto producto) {
        if (producto.getNombre() == null || producto.getNombre().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("El nombre del producto es obligatorio.");
        }
        if (producto.getPrecio() == null || producto.getPrecio() <= 0) {
            return ResponseEntity.badRequest().body("El precio debe ser mayor a 0.");
        }
        if (producto.getStock() == null || producto.getStock() < 0) {
            return ResponseEntity.badRequest().body("El stock no puede ser negativo.");
        }
        if (producto.getCategoriaId() == null) {
            return ResponseEntity.badRequest().body("Debe indicar el categoriaId del producto.");
        }
        try {
            categoriaFeignClient.buscarPorId(producto.getCategoriaId());
        } catch (FeignException.NotFound e) {
            return ResponseEntity.badRequest()
                    .body("La categoría con ID " + producto.getCategoriaId() + " no existe en el catálogo.");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("No se pudo validar la categoría porque ms-catalogo-service no está disponible.");
        }
        return null;
    }
}
