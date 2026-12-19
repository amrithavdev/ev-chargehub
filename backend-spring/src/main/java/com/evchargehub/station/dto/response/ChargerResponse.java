package com.evchargehub.station.dto.response;

import com.evchargehub.station.entity.OperationalStatus;

import java.math.BigDecimal;

public record ChargerResponse(
        Long chargerId,
        String connectorType,
        BigDecimal powerKw,
        BigDecimal tariffPerKwh,
        OperationalStatus status
) {
}