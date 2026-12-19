package com.evchargehub.station.mapper;

import com.evchargehub.station.dto.response.ChargerResponse;
import com.evchargehub.station.dto.response.StationDetailResponse;
import com.evchargehub.station.dto.response.StationSummaryResponse;
import com.evchargehub.station.entity.Charger;
import com.evchargehub.station.entity.Station;

import java.util.List;
import java.util.stream.Collectors;

public final class StationMapper {

    private StationMapper() {
    }

    public static StationSummaryResponse toSummary(Station station) {
        return new StationSummaryResponse(
                station.getStationId(),
                station.getName(),
                station.getAddress(),
                station.getCity(),
                station.getLatitude(),
                station.getLongitude(),
                station.getOpeningHours(),
                station.getStatus()
        );
    }

    public static StationDetailResponse toDetail(Station station) {
        List<ChargerResponse> chargers = station.getChargers().stream()
                .map(StationMapper::toChargerResponse)
                .collect(Collectors.toList());

        return new StationDetailResponse(
                station.getStationId(),
                station.getName(),
                station.getAddress(),
                station.getCity(),
                station.getLatitude(),
                station.getLongitude(),
                station.getOpeningHours(),
                station.getStatus(),
                chargers
        );
    }

    private static ChargerResponse toChargerResponse(Charger charger) {
        return new ChargerResponse(
                charger.getChargerId(),
                charger.getConnectorType(),
                charger.getPowerKw(),
                charger.getTariffPerKwh(),
                charger.getStatus()
        );
    }
}