package com.evchargehub.station.dto.response;

import com.evchargehub.station.entity.OperationalStatus;

import java.math.BigDecimal;
import java.util.List;

public record StationDetailResponse(
        Long stationId,
        String name,
        String address,
        String city,
        BigDecimal latitude,
        BigDecimal longitude,
        String openingHours,
        OperationalStatus status,
        List<ChargerResponse> chargers
) {
}