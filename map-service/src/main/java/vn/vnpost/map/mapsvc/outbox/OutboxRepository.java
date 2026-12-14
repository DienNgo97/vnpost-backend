package vn.vnpost.map.mapsvc.outbox;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findByStatusOrderByIdAsc(OutboxEvent.Status status, Pageable page);

    List<OutboxEvent> findByAggregateTypeAndAggregateId(String aggregateType, long aggregateId);
}
