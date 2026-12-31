package com.ems.backend.employee;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "employee_education")
public class EmployeeEducation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false, length = 200)
    private String institution;

    @Column(nullable = false, length = 120)
    private String qualification;

    @Column(length = 160)
    private String fieldOfStudy;

    private LocalDate startDate;

    private LocalDate endDate;

    @Column(length = 80)
    private String grade;

    @Column(length = 1000)
    private String description;

    protected EmployeeEducation() {
    }

    public EmployeeEducation(
            Employee employee,
            String institution,
            String qualification,
            String fieldOfStudy,
            LocalDate startDate,
            LocalDate endDate,
            String grade,
            String description) {
        this.employee = employee;
        update(institution, qualification, fieldOfStudy, startDate, endDate, grade, description);
    }

    public Long getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public String getInstitution() {
        return institution;
    }

    public String getQualification() {
        return qualification;
    }

    public String getFieldOfStudy() {
        return fieldOfStudy;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public String getGrade() {
        return grade;
    }

    public String getDescription() {
        return description;
    }

    public void update(
            String institution,
            String qualification,
            String fieldOfStudy,
            LocalDate startDate,
            LocalDate endDate,
            String grade,
            String description) {
        this.institution = institution;
        this.qualification = qualification;
        this.fieldOfStudy = fieldOfStudy;
        this.startDate = startDate;
        this.endDate = endDate;
        this.grade = grade;
        this.description = description;
    }
}
