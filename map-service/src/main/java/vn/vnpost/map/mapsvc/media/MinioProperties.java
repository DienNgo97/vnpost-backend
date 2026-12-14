package vn.vnpost.map.mapsvc.media;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.minio")
public record MinioProperties(String endpoint, String accessKey, String secretKey, String bucket, String region,
                              Duration urlTtl) {

    public MinioProperties {
        bucket = bucket == null || bucket.isBlank() ? "vnpost-media" : bucket;
        region = region == null || region.isBlank() ? "us-east-1" : region;
        urlTtl = urlTtl == null ? Duration.ofMinutes(10) : urlTtl;
    }
}
