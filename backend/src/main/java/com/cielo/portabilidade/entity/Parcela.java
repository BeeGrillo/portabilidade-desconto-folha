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
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "parcela",
        indexes = @Index(
                name = "parcela_contrato_data_desconto_idx",
                columnList = "contrato_id, data_desconto"
        )
)
public class Parcela {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "parcela_id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contrato_id", nullable = false)
    private Contrato contrato;

    @Column(name = "parcela_externa_id", nullable = false, updatable = false)
    private UUID parcelaExternaId;

    @Column(name = "valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "data_desconto", nullable = false)
    private LocalDate dataDesconto;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 12)
    private StatusParcela status;

    protected Parcela() {
    }

    public Parcela(
            Contrato contrato,
            UUID parcelaExternaId,
            BigDecimal valor,
            LocalDate dataDesconto,
            StatusParcela status
    ) {
        this.contrato = contrato;
        this.parcelaExternaId = parcelaExternaId;
        this.valor = valor;
        this.dataDesconto = dataDesconto;
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public Contrato getContrato() {
        return contrato;
    }

    public UUID getParcelaExternaId() {
        return parcelaExternaId;
    }

    public void setContrato(Contrato contrato) {
        this.contrato = contrato;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public LocalDate getDataDesconto() {
        return dataDesconto;
    }

    public void setDataDesconto(LocalDate dataDesconto) {
        this.dataDesconto = dataDesconto;
    }

    public StatusParcela getStatus() {
        return status;
    }

    public void setStatus(StatusParcela status) {
        this.status = status;
    }
}
