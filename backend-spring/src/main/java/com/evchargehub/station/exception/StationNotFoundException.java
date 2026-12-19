package com.evchargehub.station.exception;

public class StationNotFoundException extends RuntimeException {

    public StationNotFoundException(Long stationId) {
        super("Station not found: " + stationId);
    }
}