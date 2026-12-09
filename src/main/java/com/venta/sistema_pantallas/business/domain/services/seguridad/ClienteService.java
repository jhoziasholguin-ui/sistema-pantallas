package com.venta.sistema_pantallas.business.domain.services.seguridad;

import com.venta.sistema_pantallas.business.api.dtos.seguridad.ClienteRequestDto;
import com.venta.sistema_pantallas.business.api.dtos.seguridad.ClienteResponseDto;

import java.util.List;

public interface ClienteService {

    ClienteResponseDto crear(ClienteRequestDto clienteRequestDto);

    List<ClienteResponseDto> listar();

    ClienteResponseDto buscarPorId(Integer id);

    List<ClienteResponseDto> buscarPorRazonSocial(String razonSocial);

    ClienteResponseDto actualizar(Integer id, ClienteRequestDto clienteRequestDto);

    void eliminar(Integer id);
}
