package com.evchargehub.station.repository;

import com.evchargehub.station.entity.Charger;
import com.evchargehub.station.entity.OperationalStatus;
import com.evchargehub.station.entity.Station;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs against the real, locally configured MySQL database (DB_URL /
 * DB_USERNAME / DB_PASSWORD — see README.md), not an embedded
 * substitute, because this schema relies on MySQL-specific features
 * (native ENUM columns, CHECK constraints) an in-memory database would
 * not faithfully reproduce. All data inserted here runs inside
 * @DataJpaTest's default transactional rollback and is never committed
 * — this test never modifies your real data. City values are suffixed
 * with System.nanoTime() in the newer tests so counts/filters are
 * scoped to rows this test created, independent of any pre-existing
 * data already in the database.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
class StationRepositoryIntegrationTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private StationRepository stationRepository;

    @Test
    void findAllWithSpecification_filtersByCity() {
        Station chennaiStation = persistStationWithCharger("Chennai", "ACTIVE", "Type2", new BigDecimal("9.50"));
        persistStationWithCharger("Bengaluru", "ACTIVE", "CCS2", new BigDecimal("11.00"));

        Specification<Station> spec = StationSpecifications.hasCity("chenn");
        Page<Station> result = stationRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent())
                .extracting(Station::getStationId)
                .contains(chennaiStation.getStationId());
        assertThat(result.getContent())
                .allSatisfy(s -> assertThat(s.getCity()).containsIgnoringCase("chenn"));
    }

    @Test
    void findAllWithSpecification_filtersByConnectorTypeAcrossChargers() {
        Station matching = persistStationWithCharger("Chennai", "ACTIVE", "CCS2", new BigDecimal("10.00"));
        persistStationWithCharger("Chennai", "ACTIVE", "Type2", new BigDecimal("10.00"));

        // Adapted to the corrected, combined specification: connector-only
        // filtering is expressed by leaving both price bounds null.
        Specification<Station> spec = StationSpecifications.hasMatchingCharger("CCS2", null, null);
        Page<Station> result = stationRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent())
                .extracting(Station::getStationId)
                .contains(matching.getStationId());
    }

    @Test
    void findAllWithSpecification_filtersByPriceRange() {
        Station cheap = persistStationWithCharger("Chennai", "ACTIVE", "CCS2", new BigDecimal("8.00"));
        persistStationWithCharger("Chennai", "ACTIVE", "CCS2", new BigDecimal("20.00"));

        // Adapted to the corrected, combined specification: price-only
        // filtering is expressed by leaving connectorType null.
        Specification<Station> spec = StationSpecifications.hasMatchingCharger(
                null, new BigDecimal("5.00"), new BigDecimal("10.00")
        );
        Page<Station> result = stationRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent())
                .extracting(Station::getStationId)
                .contains(cheap.getStationId());
    }

    @Test
    void findAllWithSpecification_combinedConnectorAndPriceRequireSameCharger() {
        String uniqueCity = "CombinedFilterCity" + System.nanoTime();

        // Station A: no single charger satisfies both conditions —
        // one charger matches the connector but not the price, a
        // DIFFERENT charger matches the price but not the connector.
        // This is exactly the bug being corrected: must NOT match.
        Station splitMatchStation = persistStation(uniqueCity, "ACTIVE");
        persistCharger(splitMatchStation, "CCS2", new BigDecimal("50.00"));
        persistCharger(splitMatchStation, "Type2", new BigDecimal("8.00"));

        // Station B: one charger alone satisfies both conditions — must match.
        Station combinedMatchStation = persistStation(uniqueCity, "ACTIVE");
        persistCharger(combinedMatchStation, "CCS2", new BigDecimal("8.00"));

        Specification<Station> spec = Specification
                .where(StationSpecifications.hasCity(uniqueCity))
                .and(StationSpecifications.hasMatchingCharger(
                        "CCS2", new BigDecimal("5.00"), new BigDecimal("10.00")
                ));

        Page<Station> result = stationRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent())
                .extracting(Station::getStationId)
                .contains(combinedMatchStation.getStationId())
                .doesNotContain(splitMatchStation.getStationId());
    }

    @Test
    void findAllWithSpecification_paginatesWithCorrectTotals() {
        String uniqueCity = "PaginationCity" + System.nanoTime();
        persistStationWithCharger(uniqueCity, "ACTIVE", "CCS2", new BigDecimal("10.00"));
        persistStationWithCharger(uniqueCity, "ACTIVE", "CCS2", new BigDecimal("10.00"));
        persistStationWithCharger(uniqueCity, "ACTIVE", "CCS2", new BigDecimal("10.00"));

        Specification<Station> spec = StationSpecifications.hasCity(uniqueCity);

        Page<Station> firstPage = stationRepository.findAll(spec, PageRequest.of(0, 2));
        assertThat(firstPage.getContent()).hasSize(2);
        assertThat(firstPage.getTotalElements()).isEqualTo(3);
        assertThat(firstPage.getTotalPages()).isEqualTo(2);
        assertThat(firstPage.hasNext()).isTrue();

        Page<Station> secondPage = stationRepository.findAll(spec, PageRequest.of(1, 2));
        assertThat(secondPage.getContent()).hasSize(1);
        assertThat(secondPage.getTotalElements()).isEqualTo(3);
        assertThat(secondPage.hasNext()).isFalse();
    }

    @Test
    void findAllWithSpecification_filtersByStationStatus() {
        String uniqueCity = "StatusTestCity" + System.nanoTime();
        Station activeStation = persistStationWithCharger(uniqueCity, "ACTIVE", "CCS2", new BigDecimal("10.00"));
        Station maintenanceStation = persistStationWithCharger(uniqueCity, "MAINTENANCE", "CCS2", new BigDecimal("10.00"));

        Specification<Station> spec = Specification
                .where(StationSpecifications.hasCity(uniqueCity))
                .and(StationSpecifications.hasStatus(OperationalStatus.ACTIVE));

        Page<Station> result = stationRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent())
                .extracting(Station::getStationId)
                .contains(activeStation.getStationId())
                .doesNotContain(maintenanceStation.getStationId());
    }

    @Test
    void findByIdWithChargers_loadsChargerList() {
        Station station = persistStationWithCharger("Chennai", "ACTIVE", "CCS2", new BigDecimal("10.00"));

        Optional<Station> found = stationRepository.findByIdWithChargers(station.getStationId());

        assertThat(found).isPresent();
        assertThat(found.get().getChargers()).hasSize(1);
    }

    @Test
    void findByIdWithChargers_returnsEmptyForUnknownId() {
        Optional<Station> found = stationRepository.findByIdWithChargers(-1L);

        assertThat(found).isEmpty();
    }

    private Station persistStation(String city, String status) {
        Station station = new Station(
                null, "Test Station " + System.nanoTime(), "123 Test Rd", city,
                new BigDecimal("13.0827000"), new BigDecimal("80.2707000"), "24x7",
                OperationalStatus.valueOf(status)
        );
        return entityManager.persistAndFlush(station);
    }

    private void persistCharger(Station station, String connectorType, BigDecimal tariff) {
        Charger charger = new Charger(
                null, station, connectorType, new BigDecimal("50.00"), tariff, OperationalStatus.ACTIVE
        );
        entityManager.persistAndFlush(charger);
    }

    private Station persistStationWithCharger(String city, String stationStatus, String connectorType, BigDecimal tariff) {
        Station station = persistStation(city, stationStatus);
        persistCharger(station, connectorType, tariff);
        entityManager.clear();
        return stationRepository.findById(station.getStationId()).orElseThrow();
    }
}