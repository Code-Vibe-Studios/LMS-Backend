package com.example.lms.academic.course.service;

import com.example.lms.academic.course.dto.CourseResponse;
import com.example.lms.academic.course.dto.CreateCourseRequest;
import com.example.lms.academic.course.dto.UpdateCourseRequest;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.course.mapper.CourseMapper;
import com.example.lms.academic.course.repository.CourseRepository;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.service.InstituteService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CourseService {

    private final CourseRepository courseRepository;
    private final CourseMapper courseMapper;
    private final InstituteService instituteService;

    public CourseService(
            CourseRepository courseRepository,
            CourseMapper courseMapper,
            InstituteService instituteService) {
        this.courseRepository = courseRepository;
        this.courseMapper = courseMapper;
        this.instituteService = instituteService;
    }

    public CourseResponse createCourse(Long instituteId, CreateCourseRequest request) {
        Institute institute = instituteService.getInstituteEntity(instituteId);
        Course course = courseMapper.toEntity(request, institute);
        return courseMapper.toResponse(courseRepository.save(course));
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> getCourses(Long instituteId) {
        return courseRepository.findAllByInstitute_IdOrderByCreatedAtDesc(instituteId)
                .stream()
                .map(courseMapper::toResponse)
                .toList();
    }

    public CourseResponse updateCourse(Long instituteId, Long courseId, UpdateCourseRequest request) {
        Course course = getCourseEntity(instituteId, courseId);
        courseMapper.applyUpdates(course, request);
        return courseMapper.toResponse(courseRepository.save(course));
    }

    @Transactional(readOnly = true)
    public Course getCourseEntity(Long instituteId, Long courseId) {
        return courseRepository.findByIdAndInstitute_Id(courseId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
    }
}
