package vn.vnpost.map.mapsvc.search;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import vn.vnpost.map.mapsvc.place.Place;
import vn.vnpost.map.mapsvc.place.PlaceRepository;

/**
 * Scheduled job 3 of 9: every 5 minutes pushes all published places to Meilisearch, in pages
 * of 500. Upserts are idempotent, so this also repairs the index after Meilisearch was down.
 */
@Component
public class SearchIndexSyncJob {

    private static final Logger log = LoggerFactory.getLogger(SearchIndexSyncJob.class);
    private static final int PAGE = 500;

    private final PlaceRepository places;
    private final PlaceSearchService search;

    public SearchIndexSyncJob(PlaceRepository places, PlaceSearchService search) {
        this.places = places;
        this.search = search;
    }

    @Scheduled(fixedDelayString = "${app.search.sync-interval:5m}", initialDelayString = "${app.search.sync-initial-delay:1m}")
    @Transactional(readOnly = true)
    public void sync() {
        if (!search.meilisearchEnabled()) {
            return;
        }
        int page = 0;
        int total = 0;
        try {
            List<Place> batch;
            do {
                batch = places.findPublishedInBox(-90, -180, 90, 180, PageRequest.of(page++, PAGE));
                search.index(batch);
                total += batch.size();
            } while (batch.size() == PAGE);
            log.debug("Meilisearch sync pushed {} places", total);
        } catch (RuntimeException ex) {
            log.warn("Meilisearch sync failed, will retry: {}", ex.toString());
        }
    }
}
