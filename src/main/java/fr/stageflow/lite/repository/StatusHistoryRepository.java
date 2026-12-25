package fr.stageflow.lite.repository;

import fr.stageflow.lite.domain.StatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StatusHistoryRepository extends JpaRepository<StatusHistory, Long> {
    List<StatusHistory> findByEntityTypeAndEntityIdOrderByChangedAtDesc(String entityType, Long entityId);
}
