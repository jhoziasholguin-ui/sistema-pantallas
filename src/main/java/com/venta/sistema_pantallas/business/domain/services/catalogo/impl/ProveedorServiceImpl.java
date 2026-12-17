package com.venta.sistema_pantallas.business.domain.services.catalogo.impl;

import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProveedorRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.catalogo.ProveedorResponseDto;
import com.venta.sistema_pantallas.business.api.exceptions.ProveedorNoEncontradoException;
import com.venta.sistema_pantallas.business.api.exceptions.RucDuplicadoException;
import com.venta.sistema_pantallas.business.data.entities.catalogo.Proveedor;
import com.venta.sistema_pantallas.business.data.repositories.catalogo.ProveedorRepository;
import com.venta.sistema_pantallas.business.domain.services.catalogo.ProveedorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProveedorServiceImpl implements ProveedorService {

    private final ProveedorRepository proveedorRepository;

    @Override
    @Transactional
    public ProveedorResponseDto registrar(ProveedorRequestDto request) {

        if (proveedorRepository.existsByRuc(request.ruc())) {
            throw new RucDuplicadoException(request.ruc());
        }

        Proveedor proveedor = Proveedor.builder()
                .razonSocial(request.razonSocial().trim())
                .ruc(request.ruc().trim())
                .telefono(trimToNull(request.telefono()))
                .direccion(trimToNull(request.direccion()))
                .correo(trimToNull(request.correo()))
                .build();

        Proveedor guardado = proveedorRepository.save(proveedor);
        log.info("Proveedor registrado con ID {}", guardado.getIdProveedor());

        return convertirAResponse(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedorResponseDto> listar(boolean estado) {
        return proveedorRepository.findByEstado(estado).stream()
                .map(this::convertirAResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProveedorResponseDto buscarPorId(Long id) {
        return convertirAResponse(obtenerOLanzar(id));
    }

    @Override
    @Transactional
    public ProveedorResponseDto actualizar(Long id, ProveedorRequestDto request) {

        Proveedor proveedor = obtenerOLanzar(id);

        if (proveedorRepository.existsByRucAndIdProveedorNot(request.ruc(), id)) {
            throw new RucDuplicadoException(request.ruc());
        }

        proveedor.setRazonSocial(request.razonSocial().trim());
        proveedor.setRuc(request.ruc().trim());
        proveedor.setTelefono(trimToNull(request.telefono()));
        proveedor.setDireccion(trimToNull(request.direccion()));
        proveedor.setCorreo(trimToNull(request.correo()));

        Proveedor actualizado = proveedorRepository.save(proveedor);
        log.info("Proveedor actualizado con ID {}", id);

        return convertirAResponse(actualizado);
    }

    @Override
    @Transactional
    public void desactivar(Long id) {
        Proveedor proveedor = obtenerOLanzar(id);
        proveedor.setEstado(false);
        proveedorRepository.save(proveedor);
        log.info("Proveedor desactivado con ID {}", id);
    }

    @Override
    @Transactional
    public void activar(Long id) {
        Proveedor proveedor = obtenerOLanzar(id);
        proveedor.setEstado(true);
        proveedorRepository.save(proveedor);
        log.info("Proveedor activado con ID {}",id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedorResponseDto> buscarPorRazonSocial(String razonSocial, boolean estado) {
        return proveedorRepository.findByRazonSocialContainingIgnoreCaseAndEstado(razonSocial, estado).stream()
                .map(this::convertirAResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProveedorResponseDto> listarPaginado(
            boolean estado, int pagina, int tamanio, String ordenarPor, String direccion) {
        Pageable pageable = crearPageable(pagina, tamanio, ordenarPor, direccion);
        return proveedorRepository.findByEstado(estado, pageable).map(this::convertirAResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProveedorResponseDto> buscarAvanzado(
            String texto, boolean estado, int pagina, int tamanio, String ordenarPor, String direccion) {

        Pageable pageable = crearPageable(pagina, tamanio, ordenarPor, direccion);
        return proveedorRepository.buscarAvanzado(texto, estado, pageable).map(this::convertirAResponse);
    }

    // ---------- métodos privados ----------

    private Proveedor obtenerOLanzar(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new ProveedorNoEncontradoException(id));
    }

    private String trimToNull(String valor) {
        if (valor == null) return null;
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private Pageable crearPageable(int pagina, int tamanio, String ordenarPor, String direccion) {
        Sort sort = direccion.equalsIgnoreCase("desc")
                ? Sort.by(ordenarPor).descending()
                : Sort.by(ordenarPor).ascending();
        return PageRequest.of(pagina, tamanio, sort);
    }

    private ProveedorResponseDto convertirAResponse(Proveedor p) {
        return new ProveedorResponseDto(
                p.getIdProveedor(),
                p.getRazonSocial(),
                p.getRuc(),
                p.getTelefono(),
                p.getDireccion(),
                p.getCorreo(),
                p.isEstado()
        );
    }
}
