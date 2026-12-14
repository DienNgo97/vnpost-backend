package vn.vnpost.map.mapsvc.outbox;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param publishEnabled  turn on once moderation-service (system 2) accepts cases
 * @param moderationUrl   base URL of moderation-service
 * @param internalToken   shared secret for service-to-service calls (APP_INTERNAL_TOKEN)
 */
@ConfigurationProperties(prefix = "app.outbox")
public record OutboxProperties(boolean publishEnabled, String moderationUrl, String internalToken,
                               int batchSize, int maxAttempts) {

    public OutboxProperties {
        batchSize = batchSize <= 0 ? 50 : batchSize;
        maxAttempts = maxAttempts <= 0 ? 20 : maxAttempts;
    }
}
