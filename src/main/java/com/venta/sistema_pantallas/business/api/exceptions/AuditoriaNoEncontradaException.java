package com.venta.sistema_pantallas.business.api.exceptions;

public class AuditoriaNoEncontradaException extends RuntimeException {
    public AuditoriaNoEncontradaException(Long id) {
        super("No existe la auditoría con ID " + id);
    }
}
