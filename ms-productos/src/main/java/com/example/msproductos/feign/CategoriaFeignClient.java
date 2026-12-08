package com.example.msproductos.feign;

import com.example.msproductos.dto.CategoriaDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-catalogo-service")
public interface CategoriaFeignClient {

    @GetMapping("/categoria/{id}")
    CategoriaDto buscarPorId(@PathVariable("id") Integer id);
}
