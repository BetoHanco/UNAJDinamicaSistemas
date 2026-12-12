package com.example.mscatalogoservice.feign;

import com.example.mscatalogoservice.dto.ProductoDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;

@FeignClient(name = "ms-producto-service")
public interface ProductoFeignClient {

    @GetMapping("/producto/categoria/{categoriaId}")
    List<ProductoDto> buscarPorCategoria(@PathVariable("categoriaId") Integer categoriaId);
}
