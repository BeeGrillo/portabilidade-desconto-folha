package com.cielo.portabilidade.repository;

import com.cielo.portabilidade.entity.Contrato;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContratoRepository extends JpaRepository<Contrato, UUID> {

    List<Contrato> findAllByBeneficiario_Id(UUID beneficiarioId);
}
