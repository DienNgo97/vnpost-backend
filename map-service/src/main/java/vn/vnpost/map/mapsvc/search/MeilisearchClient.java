package vn.vnpost.map.mapsvc.search;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/** Minimal Meilisearch HTTP client: only what the map needs. */
public class MeilisearchClient {

    private final RestClient http;
    private final String index;

    public MeilisearchClient(SearchProperties props) {
        RestClient.Builder builder = RestClient.builder().baseUrl(props.meilisearchUrl());
        if (props.meilisearchApiKey() != null && !props.meilisearchApiKey().isBlank()) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + props.meilisearchApiKey());
        }
        this.http = builder.build();
        this.index = props.index();
    }

    /** Returns the public ids of matching places, best match first. */
    public List<String> searchIds(String query, int limit) {
        SearchResponse response = http.post()
                .uri("/indexes/{index}/search", index)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("q", query, "limit", limit, "attributesToRetrieve", List.of("id")))
                .retrieve()
                .body(SearchResponse.class);
        if (response == null || response.hits() == null) {
            return List.of();
        }
        return response.hits().stream().map(h -> String.valueOf(h.get("id"))).toList();
    }

    public void upsert(List<Map<String, Object>> documents) {
        http.post()
                .uri("/indexes/{index}/documents?primaryKey=id", index)
                .contentType(MediaType.APPLICATION_JSON)
                .body(documents)
                .retrieve()
                .toBodilessEntity();
    }

    record SearchResponse(List<Map<String, Object>> hits) {
    }
}
