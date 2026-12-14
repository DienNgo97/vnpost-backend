package vn.vnpost.map.mapsvc.search;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.search")
public record SearchProperties(boolean enabled, String meilisearchUrl, String meilisearchApiKey, String index) {

    public SearchProperties {
        if (index == null || index.isBlank()) {
            index = "places";
        }
    }
}
