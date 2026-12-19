package com.evchargehub.station.entity;

/**
 * Shared operational status for both stations and chargers — both
 * columns use the identical ENUM('ACTIVE','MAINTENANCE','INACTIVE')
 * value set in V1__init.sql, so one enum is used for both rather than
 * duplicating it.
 */
public enum OperationalStatus {
    ACTIVE,
    MAINTENANCE,
    INACTIVE
}