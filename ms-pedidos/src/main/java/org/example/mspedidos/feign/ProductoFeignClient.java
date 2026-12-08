package org.example.mspedidos.feign;

import org.example.mspedidos.dto.ProductoDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "ms-productos")
public interface ProductoFeignClient {

    @GetMapping("/producto/{id}")
    ProductoDto buscarPorId(@PathVariable("id") Integer id);

    @PutMapping("/producto/{id}/descontar-stock")
    ProductoDto descontarStock(@PathVariable("id") Integer id, @RequestParam("cantidad") Integer cantidad);
}
