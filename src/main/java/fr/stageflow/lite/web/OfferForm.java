package fr.stageflow.lite.web;

import jakarta.validation.constraints.*;

public class OfferForm {
    @NotBlank @Size(max = 160)
    private String title;
    @NotBlank @Size(max = 4000)
    private String description;
    @NotBlank
    private String department;
    @Min(1) @Max(52)
    private int durationWeeks = 12;
    @NotBlank @Size(max = 120)
    private String location;
    @Min(1) @Max(100)
    private int positions = 1;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public int getDurationWeeks() { return durationWeeks; }
    public void setDurationWeeks(int durationWeeks) { this.durationWeeks = durationWeeks; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public int getPositions() { return positions; }
    public void setPositions(int positions) { this.positions = positions; }
}
