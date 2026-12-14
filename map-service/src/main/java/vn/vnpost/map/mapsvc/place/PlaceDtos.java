package vn.vnpost.map.mapsvc.place;

import java.time.Instant;

public final class PlaceDtos {

    private PlaceDtos() {
    }

    /** Small payload for map markers. */
    public record PlaceMarker(String id, String name, String category, double lat, double lng, PlaceStatus status) {

        public static PlaceMarker of(Place p) {
            return new PlaceMarker(p.getPublicId(), p.getName(), p.getCategory(), p.getLat(), p.getLng(), p.getStatus());
        }
    }

    public record PlaceDetail(String id, String name, String category, String phone, String website,
                              double lat, double lng, String houseNumber, String street, String wardName,
                              String provinceCode, String country, PlaceStatus status, Instant updatedAt) {

        public static PlaceDetail of(Place p) {
            return new PlaceDetail(p.getPublicId(), p.getName(), p.getCategory(), p.getPhone(), p.getWebsite(),
                    p.getLat(), p.getLng(), p.getHouseNumber(), p.getStreet(), p.getWardName(),
                    p.getProvinceCode(), p.getCountry(), p.getStatus(), p.getUpdatedAt());
        }
    }
}
