package com.evchargehub.station.repository;

import com.evchargehub.station.entity.Charger;
import com.evchargehub.station.entity.OperationalStatus;
import com.evchargehub.station.entity.Station;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Composable filter predicates for station search. Each returns an
 * always-true conjunction predicate when its filter isn't applicable so
 * callers can chain all filters unconditionally with Specification.and().
 */
public final class StationSpecifications {

    private StationSpecifications() {
    }

    public static Specification<Station> hasCity(String city) {
        if (city == null || city.isBlank()) {
            return (root, query, cb) -> cb.conjunction();
        }
        String pattern = "%" + city.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("city")), pattern);
    }

    public static Specification<Station> hasStatus(OperationalStatus status) {
        if (status == null) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    /**
     * Connector type and price range must both be satisfied by the SAME
     * charger, not merely by some charger each at the station — the two
     * conditions used to be separate EXISTS subqueries, which meant a
     * station with one charger matching the connector and a different
     * charger matching the price range would incorrectly match. Both
     * conditions are predicates on the same charger subquery here, so
     * at least one single charger row must satisfy every condition
     * passed in.
     */
    public static Specification<Station> hasMatchingCharger(String connectorType, BigDecimal minPrice, BigDecimal maxPrice) {
        boolean hasConnector = connectorType != null && !connectorType.isBlank();
        boolean hasPrice = minPrice != null || maxPrice != null;

        if (!hasConnector && !hasPrice) {
            return (root, query, cb) -> cb.conjunction();
        }

        String normalizedConnector = hasConnector ? connectorType.trim().toLowerCase() : null;

        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Charger> chargerRoot = subquery.from(Charger.class);
            subquery.select(chargerRoot.get("station").get("stationId"));

            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(chargerRoot.get("station"), root));

            if (hasConnector) {
                predicates.add(cb.equal(cb.lower(chargerRoot.get("connectorType")), normalizedConnector));
            }

            if (hasPrice) {
                if (minPrice != null && maxPrice != null) {
                    predicates.add(cb.between(chargerRoot.get("tariffPerKwh"), minPrice, maxPrice));
                } else if (minPrice != null) {
                    predicates.add(cb.greaterThanOrEqualTo(chargerRoot.get("tariffPerKwh"), minPrice));
                } else {
                    predicates.add(cb.lessThanOrEqualTo(chargerRoot.get("tariffPerKwh"), maxPrice));
                }
            }

            subquery.where(predicates.toArray(new Predicate[0]));
            return cb.exists(subquery);
        };
    }
}