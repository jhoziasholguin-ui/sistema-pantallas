package com.venta.sistema_pantallas.business.api.controllers.catalogo;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoFichaResponseDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoPantallaRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProductoPantallaResponseDto;
import com.venta.sistema_pantallas.business.domain.services.catalogo.ProductoPantallaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/productos-pantalla")
@RequiredArgsConstructor
public class ProductoPantallaController {

    private static final List<String> CAMPOS_ORDEN =
            List.of("idProducto", "sku", "marca", "nombreBase", "precioVenta");

    private final ProductoPantallaService productoPantallaService;

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ALMACENERO', 'VENDEDOR')")
    @GetMapping
    public ResponseEntity<List<ProductoPantallaResponseDto>> listar(
            @RequestParam(defaultValue = "true") boolean estado
    ) {
        return ResponseEntity.ok(productoPantallaService.listar(estado));
    }


    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ALMACENERO', 'VENDEDOR')")
    @GetMapping("/buscar")
    public ResponseEntity<Page<ProductoFichaResponseDto>> buscar(
            @RequestParam(defaultValue = "") String texto,
            @RequestParam(defaultValue = "true") boolean estado,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamanio,
            @RequestParam(defaultValue = "nombreBase") String ordenarPor,
            @RequestParam(defaultValue = "asc") String direccion
    ) {
        if (pagina < 0 || tamanio < 1 || tamanio > 100
                || !CAMPOS_ORDEN.contains(ordenarPor)
                || !List.of("asc", "desc").contains(direccion.toLowerCase())) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(productoPantallaService.buscar(
                texto, estado, pagina, tamanio, ordenarPor, direccion));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ALMACENERO', 'VENDEDOR')")
    @GetMapping("/{id}")
    public ResponseEntity<ProductoPantallaResponseDto> buscarPorId(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(productoPantallaService.buscarPorId(id));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'ALMACENERO')")
    @PostMapping
    public ResponseEntity<ProductoPantallaResponseDto> crear(
            @Valid @RequestBody ProductoPantallaRequestDto request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(productoPantallaService.crear(request));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PutMapping("/{id}")
    public ResponseEntity<ProductoPantallaResponseDto> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ProductoPantallaRequestDto request
    ) {
        return ResponseEntity.ok(productoPantallaService.actualizar(id, request));
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivar(
            @PathVariable Long id
    ) {
        productoPantallaService.desactivar(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @PatchMapping("/{id}/activar")
    public ResponseEntity<Void> activar(
            @PathVariable Long id
    ) {
        productoPantallaService.activar(id);
        return ResponseEntity.noContent().build();
    }
}