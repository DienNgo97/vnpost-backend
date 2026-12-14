package vn.vnpost.map.mapsvc.review;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.vnpost.map.mapsvc.place.Visibility;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByPlaceIdAndVisibilityOrderByCreatedAtDesc(long placeId, Visibility visibility, Pageable page);

    @Query("""
            select count(r) as count, coalesce(avg(r.rating), 0) as average from Review r
            where r.placeId = :placeId and r.visibility = vn.vnpost.map.mapsvc.place.Visibility.PUBLISHED
            """)
    RatingSummary summary(@Param("placeId") long placeId);

    interface RatingSummary {
        long getCount();

        double getAverage();
    }
}
