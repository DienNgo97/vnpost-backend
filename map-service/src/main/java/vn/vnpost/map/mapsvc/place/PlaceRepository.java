package vn.vnpost.map.mapsvc.place;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlaceRepository extends JpaRepository<Place, Long> {

    Optional<Place> findByPublicIdAndVisibility(String publicId, Visibility visibility);

    @Query("""
            select p from Place p
            where p.visibility = vn.vnpost.map.mapsvc.place.Visibility.PUBLISHED
              and p.lat between :minLat and :maxLat
              and p.lng between :minLng and :maxLng
            order by p.id
            """)
    List<Place> findPublishedInBox(@Param("minLat") double minLat, @Param("minLng") double minLng,
                                   @Param("maxLat") double maxLat, @Param("maxLng") double maxLng,
                                   Pageable page);

    @Query("""
            select p from Place p
            where p.visibility = vn.vnpost.map.mapsvc.place.Visibility.PUBLISHED
              and p.nameNormalized like concat('%', :q, '%')
            order by p.name
            """)
    List<Place> searchPublishedByName(@Param("q") String normalizedQuery, Pageable page);

    @Query("select p from Place p where p.publicId in :ids and p.visibility = vn.vnpost.map.mapsvc.place.Visibility.PUBLISHED")
    List<Place> findPublishedByPublicIds(@Param("ids") List<String> publicIds);
}
