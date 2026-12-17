package com.venta.sistema_pantallas.business.api.controllers.comercial;

import com.venta.sistema_pantallas.business.api.dtos.comercial.PagoResponseDto;
import com.venta.sistema_pantallas.business.data.entities.enums.MedioPago;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoOperacionPago;
import com.venta.sistema_pantallas.business.domain.services.comercial.PagoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
@RestController
@RequestMapping("/api/v1/pagos")
@RequiredArgsConstructor
public class PagoController {

    private final PagoService pagoService;

    @GetMapping("/paginado")
    public ResponseEntity<Page<PagoResponseDto>> listarPaginado(
            @RequestParam(required = false) Long idTurno,
            @RequestParam(required = false) TipoOperacionPago tipoOperacion,
            @RequestParam(required = false) MedioPago medioPago,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamanio,
            @RequestParam(defaultValue = "fechaPago") String ordenarPor,
            @RequestParam(defaultValue = "desc") String direccion
    ) {
        return ResponseEntity.ok(
                pagoService.listarPaginado(idTurno, tipoOperacion, medioPago, desde, hasta, pagina, tamanio, ordenarPor, direccion)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<PagoResponseDto> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(pagoService.buscarPorId(id));
    }
}
