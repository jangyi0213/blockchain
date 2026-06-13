package com.example.gradecert.controller;

import com.example.gradecert.common.ApiResponse;
import com.example.gradecert.domain.CourseOffering;
import com.example.gradecert.repository.CourseOfferingRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/courses")
public class CourseController {
    private final CourseOfferingRepository courseRepository;

    public CourseController(CourseOfferingRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @GetMapping
    public ApiResponse<List<CourseOffering>> list() {
        return ApiResponse.ok(courseRepository.findAll());
    }
}

