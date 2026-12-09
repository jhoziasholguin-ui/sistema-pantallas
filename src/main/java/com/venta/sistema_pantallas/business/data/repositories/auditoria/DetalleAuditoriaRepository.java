package com.venta.sistema_pantallas.business.data.repositories.auditoria;

import com.venta.sistema_pantallas.business.data.entities.auditoria.DetalleAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetalleAuditoriaRepository
        extends JpaRepository<DetalleAuditoria,Long>
{
}
