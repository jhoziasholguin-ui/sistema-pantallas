package com.venta.sistema_pantallas.business.domain.services.comercial.impl;

import com.venta.sistema_pantallas.business.api.dtos.comercial.ClienteRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.comercial.ClienteResponseDto;
import com.venta.sistema_pantallas.business.api.exceptions.ClienteNoEncontradoException;
import com.venta.sistema_pantallas.business.api.exceptions.ConflictoNegocioException;
import com.venta.sistema_pantallas.business.api.exceptions.ReglaNegocioException;
import com.venta.sistema_pantallas.business.data.entities.comercial.Cliente;
import com.venta.sistema_pantallas.business.data.entities.comercial.ClienteFinal;
import com.venta.sistema_pantallas.business.data.entities.comercial.ClientePunto;
import com.venta.sistema_pantallas.business.data.entities.comercial.LineaCredito;
import com.venta.sistema_pantallas.business.data.entities.enums.EstadoLineaCredito;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoCliente;
import com.venta.sistema_pantallas.business.data.entities.enums.TipoPersoneria;
import com.venta.sistema_pantallas.business.data.repositories.comercial.ClienteFinalRepository;
import com.venta.sistema_pantallas.business.data.repositories.comercial.ClientePuntoRepository;
import com.venta.sistema_pantallas.business.data.repositories.comercial.ClienteRepository;
import com.venta.sistema_pantallas.business.data.repositories.comercial.LineaCreditoRepository;
import com.venta.sistema_pantallas.business.domain.mappers.comercial.ClienteMapper;
import com.venta.sistema_pantallas.business.domain.services.comercial.ClienteService;
import com.venta.sistema_pantallas.business.domain.utils.PaginacionHelper;
import com.venta.sistema_pantallas.security.UsuarioActualService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClienteServiceImpl implements ClienteService {

    private static final List<String> CAMPOS_ORDENAMIENTO = List.of(
            "idCliente", "tipoCliente", "estado"
    );

    private final ClienteRepository clienteRepository;
    private final ClienteFinalRepository clienteFinalRepository;
    private final ClientePuntoRepository clientePuntoRepository;
    private final LineaCreditoRepository lineaCreditoRepository;
    private final ClienteMapper clienteMapper;
    private final UsuarioActualService usuarioActualService;

    @Override
    @Transactional
    public ClienteResponseDto crear(ClienteRequestDto dto) {
        normalizarCampos(dto);
        if (dto.getMontoMaximoCredito() != null && !usuarioActualService.esAdministrador()) {
            throw new AccessDeniedException("Solo un ADMINISTRADOR puede aprobar una línea de crédito inicial.");
        }
        Cliente cliente;

        if (dto.getTipoCliente() == TipoCliente.FINAL) {
            validarClienteFinal(dto, null);
            cliente = clienteMapper.toClienteFinal(dto);
        } else {
            validarClientePunto(dto, null);
            cliente = clienteMapper.toClientePunto(dto);
        }

        Cliente clienteGuardado = clienteRepository.save(cliente);

        if (dto.getMontoMaximoCredito() != null) {
            if (dto.getTipoCliente() != TipoCliente.PUNTO) {
                throw new ReglaNegocioException(
                        "Solo los clientes de tipo PUNTO pueden tener una línea de crédito.");
            }
            ClientePunto clientePunto = (ClientePunto) clienteGuardado;
            LineaCredito linea = LineaCredito.builder()
                    .clientePunto(clientePunto)
                    .montoMaximo(dto.getMontoMaximoCredito().setScale(2, RoundingMode.HALF_UP))
                    .saldoUtilizado(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                    .estado(EstadoLineaCredito.ACTIVA)
                    .fechaAprobacion(dto.getFechaAprobacionCredito() != null
                            ? dto.getFechaAprobacionCredito()
                            : LocalDate.now())
                    .build();
            lineaCreditoRepository.save(linea);
            log.info("Línea de crédito inicial aprobada por {} para ClientePunto ID {}",
                    linea.getMontoMaximo(), clientePunto.getIdCliente());
        }

        log.info("Cliente {} registrado con ID {}", dto.getTipoCliente(), clienteGuardado.getIdCliente());

        return clienteMapper.toResponseDto(clienteGuardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClienteResponseDto> listar(TipoCliente tipoCliente, Boolean soloActivos) {
        List<Cliente> clientes;
        if (tipoCliente != null && Boolean.TRUE.equals(soloActivos)) {
            clientes = clienteRepository.findByTipoClienteAndEstadoTrue(tipoCliente);
        } else if (tipoCliente != null) {
            clientes = clienteRepository.findByTipoCliente(tipoCliente);
        } else if (Boolean.TRUE.equals(soloActivos)) {
            clientes = clienteRepository.findByEstadoTrue();
        } else {
            clientes = clienteRepository.findAll();
        }
        return clienteMapper.toResponseListDto(clientes);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ClienteResponseDto> listarPaginado(
            TipoCliente tipoCliente,
            Boolean estado,
            int pagina,
            int tamanio,
            String ordenarPor,
            String direccion
    ) {
        Pageable pageable = PaginacionHelper.crearPageable(
                pagina, tamanio, ordenarPor, direccion, CAMPOS_ORDENAMIENTO, "idCliente");

        return clienteRepository
                .buscarPaginado(tipoCliente, estado, pageable)
                .map(clienteMapper::toResponseDto);
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponseDto buscarPorId(Long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ClienteNoEncontradoException(id));
        return clienteMapper.toResponseDto(cliente);
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponseDto buscarPorDocumento(String documento) {
        if (documento == null || documento.isBlank()) {
            throw new ReglaNegocioException("Debe ingresar un DNI o RUC para realizar la búsqueda.");
        }
        String doc = documento.trim();

        Optional<ClienteFinal> clienteFinal = clienteFinalRepository.findByDni(doc);
        if (clienteFinal.isPresent()) {
            return clienteMapper.toResponseDto(clienteFinal.get());
        }

        Optional<ClientePunto> clientePuntoPorDni = clientePuntoRepository.findByDni(doc);
        if (clientePuntoPorDni.isPresent()) {
            return clienteMapper.toResponseDto(clientePuntoPorDni.get());
        }

        Optional<ClientePunto> clientePuntoPorRuc = clientePuntoRepository.findByRuc(doc);
        if (clientePuntoPorRuc.isPresent()) {
            return clienteMapper.toResponseDto(clientePuntoPorRuc.get());
        }

        throw new ClienteNoEncontradoException("No se encontró ningún cliente con el documento: " + doc);
    }

    @Override
    @Transactional
    public ClienteResponseDto actualizar(Long id, ClienteRequestDto dto) {
        normalizarCampos(dto);
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ClienteNoEncontradoException(id));

        if (dto.getTipoCliente() != null && dto.getTipoCliente() != cliente.getTipoCliente()) {
            throw new ReglaNegocioException(
                    "No está permitido cambiar el tipo de cliente de "
                            + cliente.getTipoCliente() + " a " + dto.getTipoCliente() + ".");
        }

        Object unproxied = Hibernate.unproxy(cliente);
        if (unproxied instanceof ClienteFinal clienteFinal) {
            validarClienteFinal(dto, id);
            clienteMapper.updateClienteFinal(dto, clienteFinal);
        } else if (unproxied instanceof ClientePunto clientePunto) {
            validarClientePunto(dto, id);
            clienteMapper.updateClientePunto(dto, clientePunto);
        } else {
            throw new ReglaNegocioException("Tipo de cliente no reconocido para actualización.");
        }

        Cliente clienteActualizado = clienteRepository.save(cliente);
        log.info("Cliente actualizado con ID {}", id);

        return clienteMapper.toResponseDto(clienteActualizado);
    }

    @Override
    @Transactional
    public ClienteResponseDto cambiarEstado(Long id, boolean estado) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ClienteNoEncontradoException(id));

        cliente.setEstado(estado);
        Cliente actualizado = clienteRepository.save(cliente);

        log.info("Estado del cliente ID {} cambiado a {}", id, estado);
        return clienteMapper.toResponseDto(actualizado);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ClienteNoEncontradoException(id));

        // Borrado lógico para preservar historial de ventas, consignaciones y créditos
        cliente.setEstado(false);
        clienteRepository.save(cliente);
        log.info("Cliente desactivado (borrado lógico) con ID {}", id);
    }

    private void normalizarCampos(ClienteRequestDto dto) {
        dto.setTelefono(trimToNull(dto.getTelefono()));
        dto.setDireccion(trimToNull(dto.getDireccion()));
        dto.setDni(trimToNull(dto.getDni()));
        dto.setNombres(trimToNull(dto.getNombres()));
        dto.setApellidos(trimToNull(dto.getApellidos()));
        dto.setRuc(trimToNull(dto.getRuc()));
        dto.setRazonSocial(trimToNull(dto.getRazonSocial()));
        dto.setNombreComercialTaller(trimToNull(dto.getNombreComercialTaller()));

        if (dto.getTipoCliente() == TipoCliente.FINAL) {
            dto.setTipoPersoneria(null);
            dto.setRuc(null);
            dto.setRazonSocial(null);
            dto.setNombreComercialTaller(null);
        } else if (dto.getTipoCliente() == TipoCliente.PUNTO) {
            if (dto.getTipoPersoneria() == TipoPersoneria.JURIDICA) {
                dto.setDni(null);
                dto.setNombres(null);
                dto.setApellidos(null);
            } else if (dto.getTipoPersoneria() == TipoPersoneria.NATURAL) {
                dto.setRuc(null);
                dto.setRazonSocial(null);
            }
        }
    }

    private String trimToNull(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void validarClienteFinal(ClienteRequestDto dto, Long idActual) {
        if (dto.getDni() == null) {
            throw new ReglaNegocioException("El DNI es obligatorio para un cliente FINAL.");
        }
        if (!dto.getDni().matches("\\d{8}")) {
            throw new ReglaNegocioException("El DNI debe contener exactamente 8 dígitos numéricos.");
        }
        if (dto.getNombres() == null) {
            throw new ReglaNegocioException("Los nombres son obligatorios para un cliente FINAL.");
        }
        if (dto.getApellidos() == null) {
            throw new ReglaNegocioException("Los apellidos son obligatorios para un cliente FINAL.");
        }

        Optional<ClienteFinal> existente = clienteFinalRepository.findByDni(dto.getDni());
        if (existente.isPresent() && !existente.get().getIdCliente().equals(idActual)) {
            throw new ConflictoNegocioException("Ya existe un cliente FINAL registrado con el DNI: " + dto.getDni());
        }
    }

    private void validarClientePunto(ClienteRequestDto dto, Long idActual) {
        if (dto.getTipoPersoneria() == null) {
            throw new ReglaNegocioException("El tipo de personería (NATURAL o JURIDICA) es obligatorio para un cliente PUNTO.");
        }

        if (dto.getTipoPersoneria() == TipoPersoneria.NATURAL) {
            if (dto.getDni() == null) {
                throw new ReglaNegocioException("El DNI es obligatorio para un cliente PUNTO con personería NATURAL.");
            }
            if (!dto.getDni().matches("\\d{8}")) {
                throw new ReglaNegocioException("El DNI debe contener exactamente 8 dígitos numéricos.");
            }
            if (dto.getNombres() == null || dto.getApellidos() == null) {
                throw new ReglaNegocioException("Los nombres y apellidos son obligatorios para un cliente PUNTO con personería NATURAL.");
            }
        } else if (dto.getTipoPersoneria() == TipoPersoneria.JURIDICA) {
            if (dto.getRuc() == null) {
                throw new ReglaNegocioException("El RUC es obligatorio para un cliente PUNTO con personería JURIDICA.");
            }
            if (!dto.getRuc().matches("\\d{11}")) {
                throw new ReglaNegocioException("El RUC debe contener exactamente 11 dígitos numéricos.");
            }
            if (dto.getRazonSocial() == null) {
                throw new ReglaNegocioException("La razón social es obligatoria para un cliente PUNTO con personería JURIDICA.");
            }
        }

        if (dto.getDni() != null) {
            Optional<ClientePunto> existenteDni = clientePuntoRepository.findByDni(dto.getDni());
            if (existenteDni.isPresent() && !existenteDni.get().getIdCliente().equals(idActual)) {
                throw new ConflictoNegocioException("Ya existe un cliente PUNTO registrado con el DNI: " + dto.getDni());
            }
        }

        if (dto.getRuc() != null) {
            Optional<ClientePunto> existenteRuc = clientePuntoRepository.findByRuc(dto.getRuc());
            if (existenteRuc.isPresent() && !existenteRuc.get().getIdCliente().equals(idActual)) {
                throw new ConflictoNegocioException("Ya existe un cliente PUNTO registrado con el RUC: " + dto.getRuc());
            }
        }
    }
}
