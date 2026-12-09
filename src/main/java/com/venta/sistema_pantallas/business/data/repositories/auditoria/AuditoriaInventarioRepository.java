package com.venta.sistema_pantallas.business.data.repositories.auditoria;

import com.venta.sistema_pantallas.business.data.entities.auditoria.AuditoriaInventario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaInventarioRepository
        extends JpaRepository<AuditoriaInventario,Long> {
}
