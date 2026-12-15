package com.venta.sistema_pantallas.business.api.controllers.auditoria;

import com.venta.sistema_pantallas.business.api.dtos.auditoria.BitacoraResponseDto;
import com.venta.sistema_pantallas.business.domain.services.auditoria.BitacoraService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/bitacora")
@RequiredArgsConstructor
public class BitacoraController {

    private final BitacoraService bitacoraService;

    @GetMapping
    public ResponseEntity<Page<BitacoraResponseDto>> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long idUsuario,
            @RequestParam(required = false) String modulo,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanio) {

        if (pagina < 0 || tamanio < 1 || tamanio > 100) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(
                bitacoraService.listar(desde, hasta, idUsuario, modulo, pagina, tamanio));
    }
}