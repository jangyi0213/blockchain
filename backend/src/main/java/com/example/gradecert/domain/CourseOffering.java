package com.example.gradecert.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "course_offering")
public class CourseOffering {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 32)
    public String courseCode;

    @Column(nullable = false, length = 128)
    public String courseName;

    @Column(nullable = false, length = 16)
    public String termCode;

    @Column(nullable = false, length = 64)
    public String teacherUsername;

    @Column(nullable = false)
    public double credits;
}

