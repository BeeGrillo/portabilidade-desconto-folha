package com.cielo.portabilidade.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "solicitacao_portabilidade",
        indexes = {
                @Index(
                        name = "solicitacao_portabilidade_atualizacao_idx",
                        columnList = "data_atualizacao DESC"
                ),
                @Index(
                        name = "solicitacao_portabilidade_contrato_idx",
                        columnList = "contrato_id"
                ),
                @Index(
                        name = "solicitacao_portabilidade_beneficiario_idx",
                        columnList = "beneficiario_id"
                )
        }
)
public class SolicitacaoPortabilidade {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "solicitacao_id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "protocolo", nullable = false, unique = true, length = 40)
    private String protocolo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "beneficiario_id", nullable = false)
    private Beneficiario beneficiario;

    @Column(name = "convenio_id", nullable = false, length = 100)
    private String convenioId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contrato_id")
    private Contrato contrato;

    @Column(name = "data_solicitacao", nullable = false)
    private Instant dataSolicitacao;

    @Column(name = "data_atualizacao", nullable = false)
    private Instant dataAtualizacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 12)
    private StatusSolicitacaoPortabilidade status;

    @Column(name = "motivo_rejeicao", length = 100)
    private String motivoRejeicao;

    protected SolicitacaoPortabilidade() {
    }

    public SolicitacaoPortabilidade(
            String protocolo,
            Beneficiario beneficiario,
            String convenioId,
            StatusSolicitacaoPortabilidade status
    ) {
        this.protocolo = protocolo;
        this.beneficiario = beneficiario;
        this.convenioId = convenioId;
        this.status = status;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (dataSolicitacao == null) {
            dataSolicitacao = now;
        }
        if (dataAtualizacao == null) {
            dataAtualizacao = dataSolicitacao;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        dataAtualizacao = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getProtocolo() {
        return protocolo;
    }

    public void setProtocolo(String protocolo) {
        this.protocolo = protocolo;
    }

    public Contrato getContrato() {
        return contrato;
    }

    public void setContrato(Contrato contrato) {
        this.contrato = contrato;
    }

    public Beneficiario getBeneficiario() {
        return beneficiario;
    }

    public String getConvenioId() {
        return convenioId;
    }

    public Instant getDataSolicitacao() {
        return dataSolicitacao;
    }

    public Instant getDataAtualizacao() {
        return dataAtualizacao;
    }

    public StatusSolicitacaoPortabilidade getStatus() {
        return status;
    }

    public void setStatus(StatusSolicitacaoPortabilidade status) {
        this.status = status;
    }

    public String getMotivoRejeicao() {
        return motivoRejeicao;
    }

    public void setMotivoRejeicao(String motivoRejeicao) {
        this.motivoRejeicao = motivoRejeicao;
    }
}
