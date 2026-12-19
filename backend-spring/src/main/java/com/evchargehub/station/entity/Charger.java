package com.evchargehub.station.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Maps to the existing `chargers` table (V1__init.sql). Read-only, same
 * rationale as Station: no setters, public all-args constructor for
 * test/fixture construction only.
 */
@Entity
@Table(name = "chargers")
public class Charger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "charger_id")
    private Long chargerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;

    @Column(name = "connector_type", nullable = false, length = 30)
    private String connectorType;

    @Column(name = "power_kw", nullable = false, precision = 6, scale = 2)
    private BigDecimal powerKw;

    @Column(name = "tariff_per_kwh", nullable = false, precision = 8, scale = 2)
    private BigDecimal tariffPerKwh;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OperationalStatus status;

    protected Charger() {
        // required by JPA
    }

    public Charger(Long chargerId, Station station, String connectorType,
                   BigDecimal powerKw, BigDecimal tariffPerKwh, OperationalStatus status) {
        this.chargerId = chargerId;
        this.station = station;
        this.connectorType = connectorType;
        this.powerKw = powerKw;
        this.tariffPerKwh = tariffPerKwh;
        this.status = status;
    }

    public Long getChargerId() {
        return chargerId;
    }

    public Station getStation() {
        return station;
    }

    public String getConnectorType() {
        return connectorType;
    }

    public BigDecimal getPowerKw() {
        return powerKw;
    }

    public BigDecimal getTariffPerKwh() {
        return tariffPerKwh;
    }

    public OperationalStatus getStatus() {
        return status;
    }
}