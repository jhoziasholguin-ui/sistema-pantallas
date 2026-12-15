package com.venta.sistema_pantallas.business.domain.services.auditoria.impl;

import com.venta.sistema_pantallas.business.api.dtos.auditoria.BitacoraResponseDto;
import com.venta.sistema_pantallas.business.data.entities.auditoria.BitacoraOperacion;
import com.venta.sistema_pantallas.business.data.repositories.auditoria.BitacoraOperacionRepository;
import com.venta.sistema_pantallas.business.domain.services.auditoria.BitacoraService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class BitacoraServiceImpl implements BitacoraService {

    private final BitacoraOperacionRepository repository;

    @Override
    @Transactional
    public void registrar(Long idUsuario, String modulo, String accion,
                          String valorAnterior, String valorNuevo, String motivo) {
        repository.save(BitacoraOperacion.builder()
                .idUsuario(idUsuario)
                .modulo(modulo)
                .accion(accion)
                .valorAnterior(valorAnterior)
                .valorNuevo(valorNuevo)
                .motivo(motivo)
                .fechaEvento(LocalDateTime.now())
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BitacoraResponseDto> listar(LocalDate desde, LocalDate hasta,
                                            Long idUsuario, String modulo, int pagina, int tamanio) {
        LocalDateTime inicio = (desde != null ? desde : LocalDate.now().minusDays(30)).atStartOfDay();
        LocalDateTime fin = (hasta != null ? hasta : LocalDate.now()).plusDays(1).atStartOfDay();
        String moduloFiltro = (modulo == null || modulo.isBlank()) ? null : modulo.trim().toUpperCase();

        Pageable pageable = PageRequest.of(pagina, tamanio, Sort.by("fechaEvento").descending());

        return repository.filtrar(inicio, fin, idUsuario, moduloFiltro, pageable)
                .map(b -> new BitacoraResponseDto(b.getIdBitacora(), b.getIdUsuario(), b.getModulo(),
                        b.getAccion(), b.getValorAnterior(), b.getValorNuevo(),
                        b.getMotivo(), b.getFechaEvento()));
    }
}