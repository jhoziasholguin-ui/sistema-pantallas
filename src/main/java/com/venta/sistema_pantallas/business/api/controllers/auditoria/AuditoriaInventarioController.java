package com.venta.sistema_pantallas.business.api.controllers.auditoria;

import com.venta.sistema_pantallas.business.api.dtos.auditoria.*;
import com.venta.sistema_pantallas.business.domain.services.auditoria.AuditoriaInventarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auditorias-inventario")
@RequiredArgsConstructor
public class AuditoriaInventarioController {

    private final AuditoriaInventarioService service;

    @PostMapping
    public ResponseEntity<AuditoriaResponseDto> iniciar(
            @Valid @RequestBody IniciarAuditoriaRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.iniciar(request));
    }

    @GetMapping
    public ResponseEntity<List<AuditoriaResumenResponseDto>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AuditoriaResponseDto> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @PutMapping("/{id}/conteo")
    public ResponseEntity<AuditoriaResponseDto> registrarConteo(
            @PathVariable Long id, @Valid @RequestBody RegistrarConteoRequestDto request) {
        return ResponseEntity.ok(service.registrarConteo(id, request));
    }

    @PostMapping("/{id}/finalizar")
    public ResponseEntity<AuditoriaResponseDto> finalizar(
            @PathVariable Long id, @Valid @RequestBody FinalizarAuditoriaRequestDto request) {
        return ResponseEntity.ok(service.finalizar(id, request));
    }

    @PostMapping("/{id}/aprobar")
    public ResponseEntity<AuditoriaResponseDto> aprobar(
            @PathVariable Long id, @Valid @RequestBody ResolverAuditoriaRequestDto request) {
        return ResponseEntity.ok(service.aprobar(id, request));
    }

    @PostMapping("/{id}/rechazar")
    public ResponseEntity<AuditoriaResponseDto> rechazar(
            @PathVariable Long id, @Valid @RequestBody ResolverAuditoriaRequestDto request) {
        return ResponseEntity.ok(service.rechazar(id, request));
    }
}