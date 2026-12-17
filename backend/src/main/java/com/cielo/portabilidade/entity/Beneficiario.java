package com.cielo.portabilidade.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "beneficiario")
public class Beneficiario {

    @Id
    @Column(name = "beneficiario_id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "nome_beneficiario", nullable = false, length = 150)
    private String nomeBeneficiario;

    @Column(name = "convenio_id", length = 100)
    private String convenioId;

    @Column(name = "autorizacao_id")
    private UUID autorizacaoId;

    @Column(name = "data_autorizacao")
    private Instant dataAutorizacao;

    protected Beneficiario() {
    }

    public Beneficiario(UUID id, String nomeBeneficiario) {
        this.id = id;
        this.nomeBeneficiario = nomeBeneficiario;
    }

    public UUID getId() {
        return id;
    }

    public String getNomeBeneficiario() {
        return nomeBeneficiario;
    }

    public String getConvenioId() {
        return convenioId;
    }

    public void setConvenioId(String convenioId) {
        this.convenioId = convenioId;
    }

    public void setNomeBeneficiario(String nomeBeneficiario) {
        this.nomeBeneficiario = nomeBeneficiario;
    }

    public UUID getAutorizacaoId() {
        return autorizacaoId;
    }

    public void setAutorizacaoId(UUID autorizacaoId) {
        this.autorizacaoId = autorizacaoId;
    }

    public Instant getDataAutorizacao() {
        return dataAutorizacao;
    }

    public void setDataAutorizacao(Instant dataAutorizacao) {
        this.dataAutorizacao = dataAutorizacao;
    }
}
