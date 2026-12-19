package com.evchargehub.station.service;

import com.evchargehub.station.dto.response.StationDetailResponse;
import com.evchargehub.station.dto.response.StationSummaryResponse;
import com.evchargehub.station.entity.OperationalStatus;
import com.evchargehub.station.entity.Station;
import com.evchargehub.station.exception.StationNotFoundException;
import com.evchargehub.station.repository.StationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StationServiceTest {

    @Mock
    private StationRepository stationRepository;

    @InjectMocks
    private StationService stationService;

    @Test
    void searchStations_mapsRepositoryPageToSummaryResponses() {
        Station station = buildStation(1L, "Test Station", "Chennai", OperationalStatus.ACTIVE);
        Pageable pageable = PageRequest.of(0, 20);
        Page<Station> repoPage = new PageImpl<>(List.of(station), pageable, 1);

        when(stationRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(repoPage);

        Page<StationSummaryResponse> result = stationService.searchStations(
                "Chennai", null, OperationalStatus.ACTIVE, null, null, pageable
        );

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).stationId()).isEqualTo(1L);
        assertThat(result.getContent().get(0).city()).isEqualTo("Chennai");
    }

    @Test
    void getStationWithChargers_throwsWhenStationMissing() {
        when(stationRepository.findByIdWithChargers(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> stationService.getStationWithChargers(99L))
                .isInstanceOf(StationNotFoundException.class);
    }

    @Test
    void getStationWithChargers_returnsDetailWhenFound() {
        Station station = buildStation(5L, "Detail Station", "Chennai", OperationalStatus.ACTIVE);
        when(stationRepository.findByIdWithChargers(5L)).thenReturn(Optional.of(station));

        StationDetailResponse detail = stationService.getStationWithChargers(5L);

        assertThat(detail.stationId()).isEqualTo(5L);
        assertThat(detail.chargers()).isEmpty();
    }

    private Station buildStation(Long id, String name, String city, OperationalStatus status) {
        return new Station(
                id, name, "123 Test Rd", city,
                new BigDecimal("13.0827000"), new BigDecimal("80.2707000"),
                "24x7", status
        );
    }
}