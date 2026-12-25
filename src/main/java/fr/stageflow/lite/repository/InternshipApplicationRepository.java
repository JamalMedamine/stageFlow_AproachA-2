package fr.stageflow.lite.repository;

import fr.stageflow.lite.domain.ApplicationStatus;
import fr.stageflow.lite.domain.InternshipApplication;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface InternshipApplicationRepository extends JpaRepository<InternshipApplication, Long> {
    List<InternshipApplication> findByStudentUsernameOrderByIdDesc(String studentUsername);
    List<InternshipApplication> findByOffer_IdOrderByIdDesc(Long offerId);
    Optional<InternshipApplication> findByIdAndStudentUsername(Long id, String studentUsername);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from InternshipApplication a where a.id = :id")
    Optional<InternshipApplication> findLockedById(@Param("id") Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from InternshipApplication a where a.id = :id and a.studentUsername = :student")
    Optional<InternshipApplication> findLockedByIdAndStudentUsername(@Param("id") Long id,
                                                                     @Param("student") String student);
    long countByOffer_Department(String department);
    long countByOffer_DepartmentAndStatus(String department, ApplicationStatus status);

    @Query("select count(a) from InternshipApplication a where a.studentUsername = :student "
            + "and a.status in :statuses")
    long countActiveForStudent(@Param("student") String student,
                               @Param("statuses") List<ApplicationStatus> statuses);
}
