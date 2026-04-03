package com.example.lms.dashboard.service;

import com.example.lms.academic.batch.repository.BatchRepository;
import com.example.lms.academic.course.repository.CourseRepository;
import com.example.lms.common.enums.RoleType;
import com.example.lms.common.enums.Status;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.dashboard.dto.InstituteAdminDashboardResponse;
import com.example.lms.dashboard.dto.InstituteAdminSummaryResponse;
import com.example.lms.dashboard.dto.SuperAdminDashboardResponse;
import com.example.lms.institute.mapper.InstituteMapper;
import com.example.lms.institute.service.InstituteService;
import com.example.lms.user.entity.User;
import com.example.lms.user.mapper.UserMapper;
import com.example.lms.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final InstituteService instituteService;
    private final UserService userService;
    private final UserMapper userMapper;
    private final InstituteMapper instituteMapper;
    private final CourseRepository courseRepository;
    private final BatchRepository batchRepository;

    public SuperAdminDashboardResponse getSuperAdminDashboard() {
        return new SuperAdminDashboardResponse(
                instituteService.countAll(),
                instituteService.countByStatus(Status.ACTIVE),
                instituteService.countByStatus(Status.INACTIVE),
                userService.countByRole(RoleType.INSTITUTE_ADMIN)
        );
    }

    public InstituteAdminDashboardResponse getInstituteAdminDashboard(Long userId) {
        User user = userService.getDetailedUser(userId);
        if (user.getInstitute() == null) {
            throw new ResourceNotFoundException("Institute context not found for user");
        }

        Long instituteId = user.getInstitute().getId();
        return new InstituteAdminDashboardResponse(
                userMapper.toResponse(user),
                instituteMapper.toSummaryResponse(user.getInstitute()),
                new InstituteAdminSummaryResponse(
                        userService.countByInstituteAndRole(instituteId, RoleType.TEACHER),
                        userService.countByInstituteAndRole(instituteId, RoleType.STUDENT),
                        courseRepository.countByInstitute_Id(instituteId),
                        batchRepository.countByInstitute_Id(instituteId)
                )
        );
    }
}
