package com.consultorio.odontologia.repository;

import com.consultorio.odontologia.entity.AuditoriaAdmin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuditoriaAdminRepository extends JpaRepository<AuditoriaAdmin, Long>,
        JpaSpecificationExecutor<AuditoriaAdmin> {
}
