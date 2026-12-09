package com.venta.sistema_pantallas.business.data.repositories.catalogo;

import com.venta.sistema_pantallas.business.data.entities.catalogo.DetalleIngreso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetalleIngresoRepository
        extends JpaRepository<DetalleIngreso,Long> {
}
