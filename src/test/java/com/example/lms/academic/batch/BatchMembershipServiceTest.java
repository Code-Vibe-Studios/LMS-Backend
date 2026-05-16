package com.example.lms.academic.batch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.lms.academic.batch.dto.BatchMembershipMutationResponse;
import com.example.lms.academic.batch.dto.BatchStudentAssignmentRequest;
import com.example.lms.academic.batch.dto.BatchTeacherAssignmentRequest;
import com.example.lms.academic.batch.dto.BatchTeacherResponse;
import com.example.lms.academic.batch.entity.Batch;
import com.example.lms.academic.batch.entity.BatchStudent;
import com.example.lms.academic.batch.entity.BatchTeacher;
import com.example.lms.academic.batch.mapper.BatchMembershipMapper;
import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.batch.repository.BatchStudentRepository;
import com.example.lms.academic.batch.repository.BatchTeacherRepository;
import com.example.lms.academic.batch.service.BatchMembershipService;
import com.example.lms.academic.course.entity.Course;
import com.example.lms.common.enums.CourseStatus;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.common.exception.BusinessRuleException;
import com.example.lms.common.exception.ForbiddenOperationException;
import com.example.lms.institute.entity.Institute;
import com.example.lms.notification.email.EmailNotificationService;
import com.example.lms.security.service.AuthenticatedUser;
import com.example.lms.user.entity.User;
import com.example.lms.user.repository.UserRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BatchMembershipServiceTest {

    private static final Long INSTITUTE_ID = 1L;
    private static final Long BATCH_ID = 100L;

    @Mock
    private BatchRepository batchRepository;

    @Mock
    private BatchTeacherRepository batchTeacherRepository;

    @Mock
    private BatchStudentRepository batchStudentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailNotificationService emailNotificationService;

    private BatchMembershipService batchMembershipService;

    private AuthenticatedUser instituteAdmin;
    private Institute institute;
    private Batch batch;

    @BeforeEach
    void setUp() {
        batchMembershipService = new BatchMembershipService(
                batchRepository,
                batchTeacherRepository,
                batchStudentRepository,
                userRepository,
                new BatchMembershipMapper(),
                emailNotificationService
        );

        instituteAdmin = new AuthenticatedUser(
                10L,
                INSTITUTE_ID,
                "admin@abc.com",
                "encoded",
                RoleType.INSTITUTE_ADMIN,
                Status.ACTIVE,
                true
        );

        institute = Institute.builder()
                .id(INSTITUTE_ID)
                .name("ABC Institute")
                .code("ABC001")
                .email("contact@abc.com")
                .phone("9876543210")
                .address("Hyderabad")
                .status(Status.ACTIVE)
                .build();

        Course course = Course.builder()
                .id(50L)
                .institute(institute)
                .title("Spring Boot")
                .description("Backend")
                .category("Programming")
                .thumbnailUrl("https://cdn.example.com/course.png")
                .status(CourseStatus.PUBLISHED)
                .build();

        batch = Batch.builder()
                .id(BATCH_ID)
                .institute(institute)
                .course(course)
                .name("Spring Boot April")
                .startDate(LocalDate.of(2026, 4, 1))
                .endDate(LocalDate.of(2026, 6, 1))
                .status(Status.ACTIVE)
                .build();
    }

    @Test
    void addTeachersShouldAppendOnlyNewTeachersAndSkipExistingMappings() {
        User teacherOne = teacher(1L, institute, Status.ACTIVE);
        User teacherTwo = teacher(2L, institute, Status.ACTIVE);

        when(batchRepository.findById(BATCH_ID)).thenReturn(Optional.of(batch));
        when(userRepository.findAllByIdIn(anyCollection())).thenReturn(List.of(teacherOne, teacherTwo));
        when(batchTeacherRepository.findAssignedTeacherIds(anyLong(), anyCollection())).thenReturn(List.of(1L));

        BatchMembershipMutationResponse response = batchMembershipService.addTeachers(
                BATCH_ID,
                new BatchTeacherAssignmentRequest(List.of(1L, 2L, 2L)),
                instituteAdmin
        );

        assertThat(response.addedCount()).isEqualTo(1);
        assertThat(response.skippedCount()).isEqualTo(1);
        assertThat(response.addedIds()).containsExactly(2L);
        assertThat(response.skippedIds()).containsExactly(1L);

        ArgumentCaptor<List<BatchTeacher>> assignmentsCaptor = ArgumentCaptor.forClass(List.class);
        verify(batchTeacherRepository).saveAll(assignmentsCaptor.capture());
        assertThat(assignmentsCaptor.getValue()).hasSize(1);
        assertThat(assignmentsCaptor.getValue().get(0).getTeacher().getId()).isEqualTo(2L);
        verify(emailNotificationService).notifyTeacherAssignedToBatch(teacherTwo, batch);
    }

    @Test
    void addStudentsShouldRejectCrossInstituteAssignments() {
        Institute otherInstitute = Institute.builder()
                .id(2L)
                .name("Other Institute")
                .code("OTH001")
                .email("other@abc.com")
                .phone("9999999999")
                .address("Chennai")
                .status(Status.ACTIVE)
                .build();
        User otherInstituteStudent = student(11L, otherInstitute, Status.ACTIVE);

        when(batchRepository.findById(BATCH_ID)).thenReturn(Optional.of(batch));
        when(userRepository.findAllByIdIn(anyCollection())).thenReturn(List.of(otherInstituteStudent));

        assertThatThrownBy(() -> batchMembershipService.addStudents(
                BATCH_ID,
                new BatchStudentAssignmentRequest(List.of(11L)),
                instituteAdmin
        ))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("does not belong to your institute");

        verify(batchStudentRepository, never()).saveAll(org.mockito.ArgumentMatchers.<List<BatchStudent>>any());
    }

    @Test
    void addTeachersShouldRejectWrongRoleAssignments() {
        User sameInstituteStudent = student(12L, institute, Status.ACTIVE);

        when(batchRepository.findById(BATCH_ID)).thenReturn(Optional.of(batch));
        when(userRepository.findAllByIdIn(anyCollection())).thenReturn(List.of(sameInstituteStudent));

        assertThatThrownBy(() -> batchMembershipService.addTeachers(
                BATCH_ID,
                new BatchTeacherAssignmentRequest(List.of(12L)),
                instituteAdmin
        ))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("role mismatch");

        verify(batchTeacherRepository, never()).saveAll(org.mockito.ArgumentMatchers.<List<BatchTeacher>>any());
    }

    @Test
    void removeTeacherShouldDeleteExistingMembership() {
        User teacher = teacher(5L, institute, Status.ACTIVE);
        BatchTeacher batchTeacher = new BatchTeacher();
        batchTeacher.setId(501L);
        batchTeacher.setBatch(batch);
        batchTeacher.setTeacher(teacher);

        when(batchRepository.findById(BATCH_ID)).thenReturn(Optional.of(batch));
        when(userRepository.findDetailedById(5L)).thenReturn(Optional.of(teacher));
        when(userRepository.findAllByIdIn(anyCollection())).thenReturn(List.of(teacher));
        when(batchTeacherRepository.findByBatch_IdAndTeacher_Id(BATCH_ID, 5L)).thenReturn(Optional.of(batchTeacher));

        BatchMembershipMutationResponse response =
                batchMembershipService.removeTeacher(BATCH_ID, 5L, instituteAdmin);

        assertThat(response.removedCount()).isEqualTo(1);
        assertThat(response.removedIds()).containsExactly(5L);
        verify(batchTeacherRepository).delete(batchTeacher);
        verify(emailNotificationService).notifyTeacherRemovedFromBatch(teacher, batch);
    }

    @Test
    void removeStudentShouldDeleteExistingMembership() {
        User student = student(15L, institute, Status.ACTIVE);
        BatchStudent batchStudent = new BatchStudent();
        batchStudent.setId(601L);
        batchStudent.setBatch(batch);
        batchStudent.setStudent(student);

        when(batchRepository.findById(BATCH_ID)).thenReturn(Optional.of(batch));
        when(userRepository.findDetailedById(15L)).thenReturn(Optional.of(student));
        when(userRepository.findAllByIdIn(anyCollection())).thenReturn(List.of(student));
        when(batchStudentRepository.findByBatch_IdAndStudent_Id(BATCH_ID, 15L)).thenReturn(Optional.of(batchStudent));

        BatchMembershipMutationResponse response =
                batchMembershipService.removeStudent(BATCH_ID, 15L, instituteAdmin);

        assertThat(response.removedCount()).isEqualTo(1);
        assertThat(response.removedIds()).containsExactly(15L);
        verify(batchStudentRepository).delete(batchStudent);
        verify(emailNotificationService).notifyStudentRemovedFromBatch(student, batch);
    }

    @Test
    void getBatchTeachersShouldReturnCurrentAssignments() {
        User teacher = teacher(7L, institute, Status.ACTIVE);
        BatchTeacher batchTeacher = new BatchTeacher();
        batchTeacher.setId(701L);
        batchTeacher.setBatch(batch);
        batchTeacher.setTeacher(teacher);

        when(batchRepository.findById(BATCH_ID)).thenReturn(Optional.of(batch));
        when(batchTeacherRepository.findAllByBatchId(BATCH_ID)).thenReturn(List.of(batchTeacher));

        List<BatchTeacherResponse> responses = batchMembershipService.getBatchTeachers(BATCH_ID, instituteAdmin);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).teacherId()).isEqualTo(7L);
        assertThat(responses.get(0).fullName()).isEqualTo("Teacher Seven");
    }

    private User teacher(Long id, Institute institute, Status status) {
        return User.builder()
                .id(id)
                .institute(institute)
                .firstName("Teacher")
                .lastName(numberWord(id))
                .email("teacher" + id + "@abc.com")
                .phone("9999999999")
                .password("encoded")
                .role(RoleType.TEACHER)
                .status(status)
                .build();
    }

    private User student(Long id, Institute institute, Status status) {
        return User.builder()
                .id(id)
                .institute(institute)
                .firstName("Student")
                .lastName(numberWord(id))
                .email("student" + id + "@abc.com")
                .phone("8888888888")
                .password("encoded")
                .role(RoleType.STUDENT)
                .status(status)
                .build();
    }

    private String numberWord(Long id) {
        return switch (id.intValue()) {
            case 1 -> "One";
            case 2 -> "Two";
            case 5 -> "Five";
            case 7 -> "Seven";
            case 11 -> "Eleven";
            case 12 -> "Twelve";
            case 15 -> "Fifteen";
            default -> "User";
        };
    }
}
