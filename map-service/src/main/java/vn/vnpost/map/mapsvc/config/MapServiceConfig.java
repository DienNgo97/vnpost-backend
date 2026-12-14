package vn.vnpost.map.mapsvc.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import vn.vnpost.map.mapsvc.search.SearchProperties;
import vn.vnpost.map.mapsvc.seed.SeedProperties;

@Configuration
@EnableConfigurationProperties({SearchProperties.class, SeedProperties.class})
public class MapServiceConfig {
}
