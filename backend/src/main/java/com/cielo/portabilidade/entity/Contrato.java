package com.cielo.portabilidade.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(
        name = "contrato",
        indexes = @Index(
                name = "contrato_beneficiario_convenio_idx",
                columnList = "beneficiario_id, convenio_id"
        )
)
public class Contrato {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "contrato_id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "convenio_id", nullable = false, length = 100)
    private String convenioId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "beneficiario_id", nullable = false)
    private Beneficiario beneficiario;

    @Column(name = "data_consulta", nullable = false)
    private Instant dataConsulta;

    @Column(name = "data_expirada", nullable = false)
    private Instant dataExpirada;

    protected Contrato() {
    }

    public Contrato(String convenioId, Beneficiario beneficiario, Instant dataExpirada) {
        this.convenioId = convenioId;
        this.beneficiario = beneficiario;
        this.dataExpirada = dataExpirada;
    }

    @PrePersist
    protected void onCreate() {
        if (dataConsulta == null) {
            dataConsulta = Instant.now();
        }
        if (dataExpirada == null) {
            dataExpirada = dataConsulta.plus(90, ChronoUnit.DAYS);
        }
    }

    public UUID getId() {
        return id;
    }

    public String getConvenioId() {
        return convenioId;
    }

    public void setConvenioId(String convenioId) {
        this.convenioId = convenioId;
    }

    public Beneficiario getBeneficiario() {
        return beneficiario;
    }

    public void setBeneficiario(Beneficiario beneficiario) {
        this.beneficiario = beneficiario;
    }

    public Instant getDataConsulta() {
        return dataConsulta;
    }

    public Instant getDataExpirada() {
        return dataExpirada;
    }

    public void setDataExpirada(Instant dataExpirada) {
        this.dataExpirada = dataExpirada;
    }
}
