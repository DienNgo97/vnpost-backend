package vn.vnpost.map.mapsvc.media;

import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Scheduled job 2 of 9: removes uploads never attached to anything within 24 hours. Runs daily at 03:00. */
@Component
public class MediaOrphanCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(MediaOrphanCleanupJob.class);

    private final MediaRepository repository;
    private final MediaStorage storage;

    public MediaOrphanCleanupJob(MediaRepository repository, MediaStorage storage) {
        this.repository = repository;
        this.storage = storage;
    }

    @Scheduled(cron = "${app.media.cleanup-cron:0 0 3 * * *}")
    @Transactional
    public void cleanup() {
        var orphans = repository.findByStatusAndCreatedAtBefore(Media.Status.UPLOADING, Instant.now().minus(Duration.ofHours(24)));
        orphans.forEach(m -> storage.delete(m.getObjectKey()));
        repository.deleteAll(orphans);
        if (!orphans.isEmpty()) {
            log.info("Removed {} unattached uploads", orphans.size());
        }
    }
}
