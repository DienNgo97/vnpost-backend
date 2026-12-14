package vn.vnpost.map.mapsvc.place;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PlaceRevisionRepository extends JpaRepository<PlaceRevision, Long> {

    List<PlaceRevision> findByPlaceIdOrderByIdAsc(long placeId);
}
