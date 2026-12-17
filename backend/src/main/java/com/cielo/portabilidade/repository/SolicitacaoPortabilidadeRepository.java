package com.cielo.portabilidade.repository;

import com.cielo.portabilidade.entity.SolicitacaoPortabilidade;
import com.cielo.portabilidade.entity.StatusSolicitacaoPortabilidade;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SolicitacaoPortabilidadeRepository
        extends JpaRepository<SolicitacaoPortabilidade, UUID> {

    List<SolicitacaoPortabilidade> findTop5ByOrderByDataAtualizacaoDescIdAsc();

    Optional<SolicitacaoPortabilidade> findByProtocolo(String protocolo);

    @Query("""
            select parcelaId
            from SolicitacaoPortabilidade solicitacao
            join solicitacao.parcelaIds parcelaId
            where solicitacao.id = :id
            """)
    List<UUID> findSelectedParcelaIdsBySolicitacaoId(@Param("id") UUID id);

    @Query("""
            select new com.cielo.portabilidade.repository.SolicitacaoStatusSnapshot(
                solicitacao.id,
                solicitacao.dataSolicitacao,
                beneficiario.id,
                solicitacao.convenioId
            )
            from SolicitacaoPortabilidade solicitacao
            join solicitacao.beneficiario beneficiario
            where solicitacao.id = :id and solicitacao.status = :status
            """)
    Optional<SolicitacaoStatusSnapshot> findPendingStatusSnapshotById(
            @Param("id") UUID id,
            @Param("status") StatusSolicitacaoPortabilidade status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select solicitacao from SolicitacaoPortabilidade solicitacao where solicitacao.id = :id")
    Optional<SolicitacaoPortabilidade> findByIdForUpdate(@Param("id") UUID id);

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
