package com.example.gradecert.controller;

import com.example.gradecert.common.ApiResponse;
import com.example.gradecert.dto.GradeDtos.GradeSubmissionRequest;
import com.example.gradecert.dto.GradeDtos.GradeSubmissionView;
import com.example.gradecert.service.GradeSubmissionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/grade-submissions")
public class GradeSubmissionController {
    private final GradeSubmissionService gradeSubmissionService;

    public GradeSubmissionController(GradeSubmissionService gradeSubmissionService) {
        this.gradeSubmissionService = gradeSubmissionService;
    }

    @PostMapping
    public ApiResponse<GradeSubmissionView> create(@Valid @RequestBody GradeSubmissionRequest request) {
        return ApiResponse.ok(gradeSubmissionService.create(request));
    }

    @GetMapping
    public ApiResponse<List<GradeSubmissionView>> list() {
        return ApiResponse.ok(gradeSubmissionService.list());
    }

    @PostMapping("/{id}/approve")
    public ApiResponse<GradeSubmissionView> approve(@PathVariable Long id) {
        return ApiResponse.ok(gradeSubmissionService.approve(id));
    }
}

