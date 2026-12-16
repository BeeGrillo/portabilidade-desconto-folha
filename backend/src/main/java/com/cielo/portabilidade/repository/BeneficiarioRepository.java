package com.cielo.portabilidade.repository;

import com.cielo.portabilidade.entity.Beneficiario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BeneficiarioRepository extends JpaRepository<Beneficiario, UUID> {
}
