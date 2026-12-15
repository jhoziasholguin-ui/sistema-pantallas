package com.venta.sistema_pantallas.business.api.exceptions;

public class ModeloNoEncontradoException extends RuntimeException {
    public ModeloNoEncontradoException(Long id) {
        super("No se encontró el modelo compatible con ID " + id);
    }
}
