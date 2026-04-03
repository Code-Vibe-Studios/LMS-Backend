package com.example.lms.academic.batch.service;

import com.example.lms.academic.batch.dto.AssignStudentsRequest;
import com.example.lms.academic.batch.dto.AssignTeachersRequest;
import com.example.lms.academic.batch.dto.BatchResponse;
import com.example.lms.academic.batch.dto.CreateBatchRequest;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.entity.BatchStudent;
import com.example.lms.academic.batch.entity.BatchTeacher;
import com.example.lms.academic.batch.mapper.BatchMapper;
import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.academic.course.service.CourseService;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.service.InstituteService;
import com.example.lms.user.entity.User;
import com.example.lms.user.service.UserService;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BatchService {

    private final BatchRepository batchRepository;
    private final BatchTeacherRepository batchTeacherRepository;
    private final BatchStudentRepository batchStudentRepository;
    private final BatchMapper batchMapper;
    private final InstituteService instituteService;
    private final CourseService courseService;
    private final UserService userService;

    public BatchService(
            BatchRepository batchRepository,
            BatchTeacherRepository batchTeacherRepository,
            BatchStudentRepository batchStudentRepository,
            BatchMapper batchMapper,
            InstituteService instituteService,
            CourseService courseService,
            UserService userService) {
        this.batchRepository = batchRepository;
        this.batchTeacherRepository = batchTeacherRepository;
        this.batchStudentRepository = batchStudentRepository;
        this.batchMapper = batchMapper;
        this.instituteService = instituteService;
        this.courseService = courseService;
        this.userService = userService;
    }

    public BatchResponse createBatch(Long instituteId, CreateBatchRequest request) {
        validateDates(request);
        Institute institute = instituteService.getInstituteEntity(instituteId);
        Course course = courseService.getCourseEntity(instituteId, request.courseId());
        Batch batch = batchMapper.toEntity(request, institute, course);
        return batchMapper.toResponse(batchRepository.save(batch), 0L, 0L);
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> getInstituteBatches(Long instituteId) {
        return toResponses(batchRepository.findAllByInstitute_IdOrderByCreatedAtDesc(instituteId));
    }

    public BatchResponse assignTeachers(Long instituteId, Long batchId, AssignTeachersRequest request) {
        Batch batch = getBatchEntity(instituteId, batchId);
        Set<Long> teacherIds = new LinkedHashSet<>(request.teacherIds());

        List<BatchTeacher> assignments = teacherIds.stream()
                .map(teacherId -> {
                    User teacher = userService.getInstituteTeacherEntity(instituteId, teacherId);
                    BatchTeacher batchTeacher = new BatchTeacher();
                    batchTeacher.setBatch(batch);
                    batchTeacher.setTeacher(teacher);
                    return batchTeacher;
                })
                .toList();

        batchTeacherRepository.deleteByBatch_Id(batchId);
        batchTeacherRepository.saveAll(assignments);
        return getBatchResponse(instituteId, batchId);
    }

    public BatchResponse assignStudents(Long instituteId, Long batchId, AssignStudentsRequest request) {
        Batch batch = getBatchEntity(instituteId, batchId);
        Set<Long> studentIds = new LinkedHashSet<>(request.studentIds());

        List<BatchStudent> assignments = studentIds.stream()
                .map(studentId -> {
                    User student = userService.getInstituteStudentEntity(instituteId, studentId);
                    BatchStudent batchStudent = new BatchStudent();
                    batchStudent.setBatch(batch);
                    batchStudent.setStudent(student);
                    return batchStudent;
                })
                .toList();

        batchStudentRepository.deleteByBatch_Id(batchId);
        batchStudentRepository.saveAll(assignments);
        return getBatchResponse(instituteId, batchId);
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> getAssignedBatchesForTeacher(Long instituteId, Long teacherId) {
        return toResponses(batchRepository.findAssignedToTeacher(teacherId, instituteId));
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> getAssignedBatchesForStudent(Long instituteId, Long studentId) {
        return toResponses(batchRepository.findAssignedToStudent(studentId, instituteId));
    }

    @Transactional(readOnly = true)
    public Batch getBatchEntity(Long instituteId, Long batchId) {
        return batchRepository.findByIdAndInstitute_Id(batchId, instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
    }

    @Transactional(readOnly = true)
    public BatchResponse getBatchResponse(Long instituteId, Long batchId) {
        return toResponses(List.of(getBatchEntity(instituteId, batchId))).get(0);
    }

    private void validateDates(CreateBatchRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessRuleException("End date cannot be before start date");
        }
    }

    private List<BatchResponse> toResponses(List<Batch> batches) {
        if (batches.isEmpty()) {
            return List.of();
        }

        List<Long> batchIds = batches.stream().map(Batch::getId).toList();
        Map<Long, Long> teacherCounts = toCountMap(batchTeacherRepository.countByBatchIds(batchIds));
        Map<Long, Long> studentCounts = toCountMap(batchStudentRepository.countByBatchIds(batchIds));

        return batches.stream()
                .map(batch -> batchMapper.toResponse(
                        batch,
                        teacherCounts.getOrDefault(batch.getId(), 0L),
                        studentCounts.getOrDefault(batch.getId(), 0L)))
                .toList();
    }

    private Map<Long, Long> toCountMap(Collection<Object[]> tuples) {
        return tuples.stream().collect(Collectors.toMap(
                tuple -> (Long) tuple[0],
                tuple -> (Long) tuple[1],
                (existing, replacement) -> existing
        ));
    }
}
