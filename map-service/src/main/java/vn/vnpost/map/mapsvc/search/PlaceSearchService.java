package vn.vnpost.map.mapsvc.search;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import vn.vnpost.map.mapsvc.place.Place;
import vn.vnpost.map.mapsvc.place.PlaceDtos.PlaceMarker;
import vn.vnpost.map.mapsvc.place.PlaceRepository;

/**
 * Searches places by name. Uses Meilisearch when app.search.enabled=true; falls back to
 * MySQL LIKE on the diacritic-free name when the flag is off or Meilisearch fails
 * (the circuit breaker "meilisearch" then skips it for a while).
 */
@Service
@Transactional(readOnly = true)
public class PlaceSearchService {

    private static final Logger log = LoggerFactory.getLogger(PlaceSearchService.class);

    private final PlaceRepository repository;
    private final SearchProperties props;
    private final MeilisearchClient meili;
    private final CircuitBreaker breaker;

    public PlaceSearchService(PlaceRepository repository, SearchProperties props, CircuitBreakerRegistry breakers) {
        this.repository = repository;
        this.props = props;
        this.meili = props.enabled() ? new MeilisearchClient(props) : null;
        this.breaker = breakers.circuitBreaker("meilisearch");
    }

    public boolean meilisearchEnabled() {
        return props.enabled();
    }

    public List<PlaceMarker> search(String query, int limit) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        if (meili == null) {
            return searchMysql(query, limit);
        }
        try {
            return breaker.executeSupplier(() -> searchMeilisearch(query, limit));
        } catch (RuntimeException ex) {
            log.warn("Meilisearch unavailable, using MySQL LIKE: {}", ex.toString());
            return searchMysql(query, limit);
        }
    }

    private List<PlaceMarker> searchMeilisearch(String query, int limit) {
        List<String> ids = meili.searchIds(query, limit);
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<String, Integer> rank = new java.util.HashMap<>();
        for (int i = 0; i < ids.size(); i++) {
            rank.put(ids.get(i), i);
        }
        return repository.findPublishedByPublicIds(ids).stream()
                .sorted(Comparator.comparingInt(p -> rank.getOrDefault(p.getPublicId(), Integer.MAX_VALUE)))
                .map(PlaceMarker::of)
                .toList();
    }

    public List<PlaceMarker> searchMysql(String query, int limit) {
        String q = TextNormalizer.normalize(query).replace("%", "").replace("_", "");
        return repository.searchPublishedByName(q, PageRequest.of(0, limit)).stream()
                .map(PlaceMarker::of)
                .toList();
    }

    /** Pushes documents to Meilisearch; no-op when search is disabled. */
    public void index(List<Place> places) {
        if (meili != null && !places.isEmpty()) {
            breaker.executeRunnable(() -> meili.upsert(places.stream().map(PlaceSearchService::toDocument).toList()));
        }
    }

    /** Document shape pushed to Meilisearch. */
    public static Map<String, Object> toDocument(Place p) {
        return Map.<String, Object>of(
                "id", p.getPublicId(),
                "name", p.getName(),
                "category", p.getCategory(),
                "street", p.getStreet() == null ? "" : p.getStreet(),
                "ward", p.getWardName() == null ? "" : p.getWardName(),
                "province", p.getProvinceCode());
    }

}
