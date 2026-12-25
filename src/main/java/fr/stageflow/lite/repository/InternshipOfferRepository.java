package fr.stageflow.lite.repository;

import fr.stageflow.lite.domain.InternshipOffer;
import fr.stageflow.lite.domain.OfferStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface InternshipOfferRepository extends JpaRepository<InternshipOffer, Long> {
    List<InternshipOffer> findByTutorUsernameOrderByIdDesc(String tutorUsername);
    List<InternshipOffer> findByDepartmentAndStatusOrderByIdDesc(String department, OfferStatus status);
    List<InternshipOffer> findByDepartmentOrderByIdDesc(String department);
    Optional<InternshipOffer> findByIdAndTutorUsername(Long id, String tutorUsername);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from InternshipOffer o where o.id = :id")
    Optional<InternshipOffer> findLockedById(@Param("id") Long id);
}
