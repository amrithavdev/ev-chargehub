package com.evchargehub.station.controller;

import com.evchargehub.station.dto.response.StationDetailResponse;
import com.evchargehub.station.dto.response.StationSummaryResponse;
import com.evchargehub.station.entity.OperationalStatus;
import com.evchargehub.station.service.StationService;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Station Discovery API. Currently unauthenticated — the PDF marks
 * these endpoints "User" access, but Spring Security/JWT has not been
 * implemented yet in this project (a separate, future module).
 */
@RestController
@RequestMapping("/api/v1/stations")
@Validated
public class StationController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("name", "city", "createdAt");
    private static final int MAX_PAGE_SIZE = 100;

    private final StationService stationService;

    public StationController(StationService stationService) {
        this.stationService = stationService;
    }

    @GetMapping
    public ResponseEntity<Page<StationSummaryResponse>> searchStations(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String connectorType,
            @RequestParam(required = false) OperationalStatus status,
            @RequestParam(required = false) @DecimalMin(value = "0", message = "minPrice must not be negative") BigDecimal minPrice,
            @RequestParam(required = false) @DecimalMin(value = "0", message = "maxPrice must not be negative") BigDecimal maxPrice,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page must not be negative") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "size must be at least 1") @Max(value = MAX_PAGE_SIZE, message = "size must not exceed 100") int size,
            @RequestParam(defaultValue = "name,asc") String sort
    ) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("minPrice must not be greater than maxPrice");
        }

        Pageable pageable = PageRequest.of(page, size, resolveSort(sort));
        Page<StationSummaryResponse> result = stationService.searchStations(
                city, connectorType, status, minPrice, maxPrice, pageable
        );
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/chargers")
    public ResponseEntity<StationDetailResponse> getStationWithChargers(@PathVariable("id") Long id) {
        StationDetailResponse response = stationService.getStationWithChargers(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Accepts exactly "field" or "field,direction". direction, when
     * present, must be exactly "asc" or "desc" (case-insensitive) and
     * must not be empty. More than one comma (extra segments) is
     * rejected. Any failure is a 400, via IllegalArgumentException.
     */
    private Sort resolveSort(String sortParam) {
        String[] parts = sortParam.split(",", -1);

        if (parts.length > 2) {
            throw new IllegalArgumentException(
                    "Invalid sort parameter: " + sortParam + ". Expected format 'field' or 'field,direction'."
            );
        }

        String field = parts[0].trim();
        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            throw new IllegalArgumentException(
                    "Unsupported sort field: " + field + ". Allowed values: " + ALLOWED_SORT_FIELDS
            );
        }

        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length == 2) {
            String directionPart = parts[1].trim();
            if (directionPart.isEmpty()) {
                throw new IllegalArgumentException(
                        "Invalid sort direction: direction must not be empty when a comma is present."
                );
            }
            if ("asc".equalsIgnoreCase(directionPart)) {
                direction = Sort.Direction.ASC;
            } else if ("desc".equalsIgnoreCase(directionPart)) {
                direction = Sort.Direction.DESC;
            } else {
                throw new IllegalArgumentException(
                        "Invalid sort direction: " + directionPart + ". Allowed values: asc, desc."
                );
            }
        }

        return Sort.by(direction, field);
    }
}