package com.taller.ecommerce.repository;

import com.taller.ecommerce.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {


    List<AuditLog> findByEntityAndEntityIdOrderByTimestampDesc(String entity, Long entityId);

    List<AuditLog> findByUserIdOrderByTimestampDesc(Long userId);
}
