package com.evchargehub.station.controller;

import com.evchargehub.station.dto.response.StationDetailResponse;
import com.evchargehub.station.dto.response.StationSummaryResponse;
import com.evchargehub.station.entity.OperationalStatus;
import com.evchargehub.station.exception.StationNotFoundException;
import com.evchargehub.station.service.StationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StationController.class)
class StationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StationService stationService;

    @Test
    void searchStations_returnsOkWithEmptyPage() throws Exception {
        Pageable pageable = PageRequest.of(0, 20);
        Page<StationSummaryResponse> emptyPage = new PageImpl<>(List.of(), pageable, 0);
        when(stationService.searchStations(any(), any(), any(), any(), any(), any()))
                .thenReturn(emptyPage);

        mockMvc.perform(get("/api/v1/stations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void searchStations_rejectsInvalidStatusValue() throws Exception {
        mockMvc.perform(get("/api/v1/stations").param("status", "NOT_A_STATUS"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchStations_rejectsNegativePageSize() throws Exception {
        mockMvc.perform(get("/api/v1/stations").param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchStations_rejectsUnsupportedSortField() throws Exception {
        mockMvc.perform(get("/api/v1/stations").param("sort", "tariffPerKwh,asc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchStations_rejectsMinPriceGreaterThanMaxPrice() throws Exception {
        mockMvc.perform(get("/api/v1/stations")
                        .param("minPrice", "20")
                        .param("maxPrice", "10"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchStations_rejectsInvalidSortDirection() throws Exception {
        mockMvc.perform(get("/api/v1/stations").param("sort", "name,DESCX"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchStations_rejectsEmptySortDirection() throws Exception {
        mockMvc.perform(get("/api/v1/stations").param("sort", "name,"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchStations_rejectsSortWithExtraCommaSeparatedValues() throws Exception {
        mockMvc.perform(get("/api/v1/stations").param("sort", "name,asc,extra"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchStations_acceptsValidDescendingSort() throws Exception {
        Pageable pageable = PageRequest.of(0, 20);
        Page<StationSummaryResponse> emptyPage = new PageImpl<>(List.of(), pageable, 0);
        when(stationService.searchStations(any(), any(), any(), any(), any(), any()))
                .thenReturn(emptyPage);

        mockMvc.perform(get("/api/v1/stations").param("sort", "city,desc"))
                .andExpect(status().isOk());
    }

    @Test
    void getStationWithChargers_returnsOkWhenFound() throws Exception {
        StationDetailResponse detail = new StationDetailResponse(
                1L, "Test Station", "123 Test Rd", "Chennai",
                new BigDecimal("13.0827000"), new BigDecimal("80.2707000"), "24x7",
                OperationalStatus.ACTIVE, List.of()
        );
        when(stationService.getStationWithChargers(1L)).thenReturn(detail);

        mockMvc.perform(get("/api/v1/stations/1/chargers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stationId").value(1))
                .andExpect(jsonPath("$.city").value("Chennai"));
    }

    @Test
    void getStationWithChargers_returnsNotFoundWhenMissing() throws Exception {
        when(stationService.getStationWithChargers(99L))
                .thenThrow(new StationNotFoundException(99L));

        mockMvc.perform(get("/api/v1/stations/99/chargers"))
                .andExpect(status().isNotFound());
    }
}