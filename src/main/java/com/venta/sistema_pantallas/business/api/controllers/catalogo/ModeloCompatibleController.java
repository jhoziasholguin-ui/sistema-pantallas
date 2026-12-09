package com.venta.sistema_pantallas.business.api.controllers.catalogo;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.ModeloCompatibleRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ModeloCompatibleResponseDto;
import com.venta.sistema_pantallas.business.domain.services.catalogo.ModeloCompatibleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/modelos-compatibles")
@RequiredArgsConstructor
public class ModeloCompatibleController {

    private final ModeloCompatibleService service;

    @GetMapping
    public ResponseEntity<List<ModeloCompatibleResponseDto>> listar(){

        List<ModeloCompatibleResponseDto> modelos = service.listarTodos();
        return ResponseEntity.ok(modelos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ModeloCompatibleResponseDto> buscarPorId(
            @PathVariable Long id
    ){
        ModeloCompatibleResponseDto modelo = service.buscarPorId(id);
        return ResponseEntity.ok(modelo);
    }

    @PostMapping
    public ResponseEntity<ModeloCompatibleResponseDto> crear(
            @Valid @RequestBody ModeloCompatibleRequestDto request
    ){
        ModeloCompatibleResponseDto modelo = service.registrar(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(modelo);
    }
}
