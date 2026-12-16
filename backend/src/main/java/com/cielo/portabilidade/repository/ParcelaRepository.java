package com.cielo.portabilidade.repository;

import com.cielo.portabilidade.entity.Parcela;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ParcelaRepository extends JpaRepository<Parcela, UUID> {
}
