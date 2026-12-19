package com.evchargehub.station.service;

import com.evchargehub.station.dto.response.StationDetailResponse;
import com.evchargehub.station.dto.response.StationSummaryResponse;
import com.evchargehub.station.entity.OperationalStatus;
import com.evchargehub.station.entity.Station;
import com.evchargehub.station.exception.StationNotFoundException;
import com.evchargehub.station.mapper.StationMapper;
import com.evchargehub.station.repository.StationRepository;
import com.evchargehub.station.repository.StationSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Transactional(readOnly = true)
public class StationService {

    private final StationRepository stationRepository;

    public StationService(StationRepository stationRepository) {
        this.stationRepository = stationRepository;
    }

    public Page<StationSummaryResponse> searchStations(
            String city,
            String connectorType,
            OperationalStatus status,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable
    ) {
        Specification<Station> spec = Specification
                .where(StationSpecifications.hasCity(city))
                .and(StationSpecifications.hasStatus(status))
                .and(StationSpecifications.hasMatchingCharger(connectorType, minPrice, maxPrice));

        Page<Station> stations = stationRepository.findAll(spec, pageable);
        return stations.map(StationMapper::toSummary);
    }

    public StationDetailResponse getStationWithChargers(Long stationId) {
        Station station = stationRepository.findByIdWithChargers(stationId)
                .orElseThrow(() -> new StationNotFoundException(stationId));
        return StationMapper.toDetail(station);
    }
}