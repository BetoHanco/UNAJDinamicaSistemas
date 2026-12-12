package com.example.mscatalogoservice.controller;

import com.example.mscatalogoservice.dto.ProductoDto;
import com.example.mscatalogoservice.entity.Categoria;
import com.example.mscatalogoservice.feign.ProductoFeignClient;
import com.example.mscatalogoservice.service.CategoriaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/categoria")
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;
    private final ProductoFeignClient productoFeignClient;

    @Value("${server.port}") // <-- 4. Leer el puerto activo (8081 u 8084)
    private String puerto;

    @GetMapping
    public ResponseEntity<List<Categoria>> listar() {
        return ResponseEntity.ok(categoriaService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> buscar(@PathVariable Integer id) {
        log.info("Categoria {} atendida por la instancia del puerto {}", id, puerto);
        return categoriaService.buscarPorId(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("La categoría con ID " + id + " no existe."));
    }

    @GetMapping("/{id}/productos")
    public ResponseEntity<?> listarProductosPorCategoria(@PathVariable Integer id) {
        if (categoriaService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("La categoría con ID " + id + " no existe.");
        }
        try {
            List<ProductoDto> productos = productoFeignClient.buscarPorCategoria(id);
            return ResponseEntity.ok(productos);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("No se pudieron obtener los productos porque ms-productos no está disponible.");
        }
    }

    @PostMapping
    public ResponseEntity<?> guardar(@RequestBody Categoria categoria) {
        if (categoria.getNombre() == null || categoria.getNombre().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("El nombre de la categoría es obligatorio.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(categoriaService.guardar(categoria));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id,
                                        @RequestBody Categoria categoria) {
        if (categoriaService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("La categoría con ID " + id + " no existe.");
        }
        if (categoria.getNombre() == null || categoria.getNombre().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("El nombre de la categoría es obligatorio.");
        }
        return ResponseEntity.ok(categoriaService.actualizar(id, categoria));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Integer id) {
        if (categoriaService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("La categoría con ID " + id + " no existe.");
        }
        categoriaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}

