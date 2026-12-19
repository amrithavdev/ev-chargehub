package com.evchargehub.station.repository;

import com.evchargehub.station.entity.Station;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StationRepository extends JpaRepository<Station, Long>, JpaSpecificationExecutor<Station> {

    /**
     * Single query, join-fetching the station's chargers — avoids N+1
     * for the one-station detail view. Safe to JOIN FETCH here because
     * exactly one station is targeted; no cartesian blow-up across
     * stations as would happen in a list query.
     */
    @Query("SELECT DISTINCT s FROM Station s LEFT JOIN FETCH s.chargers WHERE s.stationId = :stationId")
    Optional<Station> findByIdWithChargers(@Param("stationId") Long stationId);
}