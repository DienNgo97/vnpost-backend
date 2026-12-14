package vn.vnpost.map.mapsvc.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import vn.vnpost.map.mapsvc.auth.AuthProperties;
import vn.vnpost.map.mapsvc.media.MinioProperties;
import vn.vnpost.map.mapsvc.outbox.OutboxProperties;
import vn.vnpost.map.mapsvc.search.SearchProperties;
import vn.vnpost.map.mapsvc.seed.SeedProperties;

@Configuration
@EnableConfigurationProperties({SearchProperties.class, SeedProperties.class, AuthProperties.class,
        MinioProperties.class, OutboxProperties.class})
public class MapServiceConfig {
}
