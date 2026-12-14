package vn.vnpost.map.mapsvc.seed;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.seed")
public record SeedProperties(boolean enabled, int places, long randomSeed) {

    public SeedProperties {
        if (places <= 0) {
            places = 1000;
        }
        if (randomSeed == 0) {
            randomSeed = 2026L;
        }
    }
}
