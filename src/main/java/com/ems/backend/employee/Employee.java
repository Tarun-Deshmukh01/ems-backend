package com.ems.backend.employee;

import java.time.Instant;
import java.time.LocalDate;

import com.ems.backend.department.Department;
import com.ems.backend.designation.Designation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "employees")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String employeeCode;

    @Column(nullable = false, length = 120)
    private String firstName;

    @Column(length = 120)
    private String middleName;

    @Column(nullable = false, length = 120)
    private String lastName;

    @Column(length = 120)
    private String preferredName;

    @Column(nullable = false, unique = true, length = 254)
    private String workEmail;

    @Column(length = 254)
    private String personalEmail;

    @Column(length = 40)
    private String phone;

    private LocalDate dateOfBirth;

    @Column(nullable = false)
    private LocalDate dateOfJoining;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmploymentStatus employmentStatus;

    @Column(length = 1000)
    private String profilePhotoUrl;

    @Column(columnDefinition = "text")
    private String address;

    @Column(length = 120)
    private String emergencyContactName;

    @Column(length = 40)
    private String emergencyContactPhone;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "designation_id", nullable = false)
    private Designation designation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id")
    private Employee manager;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Employee() {
    }

    public Employee(
            String employeeCode,
            String firstName,
            String middleName,
            String lastName,
            String workEmail,
            LocalDate dateOfJoining,
            EmploymentStatus employmentStatus,
            Department department,
            Designation designation,
            Employee manager,
            String profilePhotoUrl) {
        this.employeeCode = employeeCode;
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.workEmail = workEmail;
        this.dateOfJoining = dateOfJoining;
        this.employmentStatus = employmentStatus;
        this.department = department;
        this.designation = designation;
        this.manager = manager;
        this.profilePhotoUrl = profilePhotoUrl;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getPreferredName() {
        return preferredName;
    }

    public String getWorkEmail() {
        return workEmail;
    }

    public String getPersonalEmail() {
        return personalEmail;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public LocalDate getDateOfJoining() {
        return dateOfJoining;
    }

    public EmploymentStatus getEmploymentStatus() {
        return employmentStatus;
    }

    public String getProfilePhotoUrl() {
        return profilePhotoUrl;
    }

    public String getAddress() {
        return address;
    }

    public String getEmergencyContactName() {
        return emergencyContactName;
    }

    public String getEmergencyContactPhone() {
        return emergencyContactPhone;
    }

    public Department getDepartment() {
        return department;
    }

    public Designation getDesignation() {
        return designation;
    }

    public Employee getManager() {
        return manager;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public String getFullName() {
        return String.join(" ", firstName, middleName == null ? "" : middleName, lastName)
                .replaceAll("\\s+", " ")
                .trim();
    }

    public void update(
            String employeeCode,
            String firstName,
            String middleName,
            String lastName,
            String workEmail,
            LocalDate dateOfJoining,
            EmploymentStatus employmentStatus,
            Department department,
            Designation designation,
            Employee manager,
            String profilePhotoUrl) {
        this.employeeCode = employeeCode;
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.workEmail = workEmail;
        this.dateOfJoining = dateOfJoining;
        this.employmentStatus = employmentStatus;
        this.department = department;
        this.designation = designation;
        this.manager = manager;
        this.profilePhotoUrl = profilePhotoUrl;
    }

    public void updatePersonalDetails(
            String preferredName,
            String personalEmail,
            String phone,
            LocalDate dateOfBirth,
            String address,
            String emergencyContactName,
            String emergencyContactPhone) {
        this.preferredName = preferredName;
        this.personalEmail = personalEmail;
        this.phone = phone;
        this.dateOfBirth = dateOfBirth;
        this.address = address;
        this.emergencyContactName = emergencyContactName;
        this.emergencyContactPhone = emergencyContactPhone;
    }

    public void setEmploymentStatus(EmploymentStatus employmentStatus) {
        this.employmentStatus = employmentStatus;
    }
}
