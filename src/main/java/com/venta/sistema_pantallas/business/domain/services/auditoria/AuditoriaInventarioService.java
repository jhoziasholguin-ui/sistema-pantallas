package com.venta.sistema_pantallas.business.domain.services.auditoria;

import com.venta.sistema_pantallas.business.api.dtos.auditoria.*;

import java.util.List;

public interface AuditoriaInventarioService {
    AuditoriaResponseDto iniciar(IniciarAuditoriaRequestDto request);
    List<AuditoriaResumenResponseDto> listar();
    AuditoriaResponseDto buscarPorId(Long id);
    AuditoriaResponseDto registrarConteo(Long id, RegistrarConteoRequestDto request);
    AuditoriaResponseDto finalizar(Long id, FinalizarAuditoriaRequestDto request);
    AuditoriaResponseDto aprobar(Long id, ResolverAuditoriaRequestDto request);
    AuditoriaResponseDto rechazar(Long id, ResolverAuditoriaRequestDto request);
}
