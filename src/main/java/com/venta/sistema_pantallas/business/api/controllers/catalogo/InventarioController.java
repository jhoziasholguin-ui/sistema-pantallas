package com.venta.sistema_pantallas.business.api.controllers.catalogo;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.CuarentenaIngresoRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.CuarentenaSalidaRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.MovimientoInventarioResponseDto;
import com.venta.sistema_pantallas.business.domain.services.catalogo.CuarentenaService;
import com.venta.sistema_pantallas.business.domain.services.catalogo.InventarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/inventario")
@RequiredArgsConstructor
public class InventarioController {

    private final InventarioService inventarioService;
    private final CuarentenaService cuarentenaService;

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ALMACENERO', 'VENDEDOR')")
    @GetMapping("/productos/{idProducto}/movimientos")
    public ResponseEntity<Page<MovimientoInventarioResponseDto>> movimientos(
            @PathVariable Long idProducto,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanio) {
        if (pagina < 0 || tamanio < 1 || tamanio > 100) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(inventarioService.listarMovimientos(idProducto, pagina, tamanio));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ALMACENERO')")
    @PostMapping("/cuarentena/ingreso")
    public ResponseEntity<Void> ingresarCuarentena(
            @Valid @RequestBody CuarentenaIngresoRequestDto request) {
        cuarentenaService.ingresar(request);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ALMACENERO')")
    @PostMapping("/cuarentena/salida")
    public ResponseEntity<Void> sacarCuarentena(
            @Valid @RequestBody CuarentenaSalidaRequestDto request) {
        cuarentenaService.sacar(request);
        return ResponseEntity.noContent().build();
    }
}