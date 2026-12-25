package fr.stageflow.lite.domain;

import jakarta.persistence.*;

@Entity
public class InternshipOffer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false, length = 4000)
    private String description;
    @Column(nullable = false)
    private String department;
    @Column(nullable = false)
    private int durationWeeks;
    @Column(nullable = false)
    private String location;
    @Column(nullable = false)
    private int positions;
    @Column(nullable = false)
    private int assignedPositions;
    @Column(nullable = false)
    private String company;
    @Column(nullable = false)
    private String tutorUsername;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private OfferStatus status;
    private String refusalReason;

    protected InternshipOffer() {}

    public InternshipOffer(String title, String description, String department, int durationWeeks,
                           String location, int positions, String company, String tutorUsername) {
        this.title = title;
        this.description = description;
        this.department = department;
        this.durationWeeks = durationWeeks;
        this.location = location;
        this.positions = positions;
        this.company = company;
        this.tutorUsername = tutorUsername;
        this.status = OfferStatus.DRAFT;
    }

    public void edit(String title, String description, String department, int durationWeeks,
                     String location, int positions) {
        this.title = title;
        this.description = description;
        this.department = department;
        this.durationWeeks = durationWeeks;
        this.location = location;
        this.positions = positions;
    }

    public void setStatus(OfferStatus status) { this.status = status; }
    public void setRefusalReason(String refusalReason) { this.refusalReason = refusalReason; }
    public void setAssignedPositions(int assignedPositions) { this.assignedPositions = assignedPositions; }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getDepartment() { return department; }
    public int getDurationWeeks() { return durationWeeks; }
    public String getLocation() { return location; }
    public int getPositions() { return positions; }
    public int getAssignedPositions() { return assignedPositions; }
    public String getCompany() { return company; }
    public String getTutorUsername() { return tutorUsername; }
    public OfferStatus getStatus() { return status; }
    public String getRefusalReason() { return refusalReason; }
}
