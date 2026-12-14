package vn.vnpost.map.mapsvc.place;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

/** Response shapes. Cached ones implement Serializable because the Redis cache stores them. */
public final class PlaceDtos {

    private PlaceDtos() {
    }

    /** Small payload for map markers. */
    public record PlaceMarker(String id, String name, String category, double lat, double lng, PlaceStatus status)
            implements Serializable {

        public static PlaceMarker of(Place p) {
            return new PlaceMarker(p.getPublicId(), p.getName(), p.getCategory(), p.getLat(), p.getLng(), p.getStatus());
        }
    }

    public record PlaceDetail(String id, String name, String category, String phone, String website,
                              double lat, double lng, String houseNumber, String street, String wardName,
                              String provinceCode, String country, PlaceStatus status,
                              List<OpeningHours.Slot> openingHours, List<Long> mediaIds,
                              double ratingAverage, long ratingCount, Instant updatedAt) implements Serializable {
    }
}
