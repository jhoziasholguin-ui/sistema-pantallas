package com.venta.sistema_pantallas.business.data.repositories.catalogo;

import com.venta.sistema_pantallas.business.data.entities.catalogo.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProveedorRepository
        extends JpaRepository<Proveedor,Long> {
}
