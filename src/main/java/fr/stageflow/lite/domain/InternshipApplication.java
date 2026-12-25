package fr.stageflow.lite.domain;

import jakarta.persistence.*;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"student_username", "offer_id"}))
public class InternshipApplication {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "student_username", nullable = false)
    private String studentUsername;
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    private InternshipOffer offer;
    @Column(nullable = false, length = 4000)
    private String coverLetter;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private ApplicationStatus status;

    protected InternshipApplication() {}

    public InternshipApplication(String studentUsername, InternshipOffer offer, String coverLetter) {
        this.studentUsername = studentUsername;
        this.offer = offer;
        this.coverLetter = coverLetter;
        this.status = ApplicationStatus.SUBMITTED;
    }

    public void setStatus(ApplicationStatus status) { this.status = status; }
    public Long getId() { return id; }
    public String getStudentUsername() { return studentUsername; }
    public InternshipOffer getOffer() { return offer; }
    public String getCoverLetter() { return coverLetter; }
    public ApplicationStatus getStatus() { return status; }
}
