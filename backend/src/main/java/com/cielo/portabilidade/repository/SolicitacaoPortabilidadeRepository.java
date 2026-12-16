package com.cielo.portabilidade.repository;

import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SolicitacaoPortabilidadeRepository
        extends JpaRepository<SolicitacaoPortabilidade, UUID> {

    @Query("""
            select solicitacao.id
            from SolicitacaoPortabilidade solicitacao
            where solicitacao.status = :status
            order by solicitacao.dataSolicitacao, solicitacao.id
            """)
    List<UUID> findIdsByStatusOrderByDataSolicitacao(
            @Param("status") StatusSolicitacaoPortabilidade status
    );
}
