package com.example.lms.institute;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.lms.common.enums.Status;
import com.example.lms.common.exception.ConflictException;
import com.example.lms.institute.dto.CreateInstituteRequest;
import com.example.lms.institute.mapper.InstituteMapper;
import com.example.lms.institute.repository.InstituteRepository;
import com.example.lms.institute.service.InstituteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InstituteServiceTest {

    @Mock
    private InstituteRepository instituteRepository;

    @Mock
    private InstituteMapper instituteMapper;

    private InstituteService instituteService;

    @BeforeEach
    void setUp() {
        instituteService = new InstituteService(instituteRepository, instituteMapper);
    }

    @Test
    void createInstituteShouldRejectDuplicateNormalizedCode() {
        CreateInstituteRequest request = new CreateInstituteRequest(
                "ABC Institute",
                "abc001",
                "contact@abc.com",
                "9876543210",
                "Hyderabad",
                Status.ACTIVE
        );

        when(instituteRepository.existsByCode("ABC001")).thenReturn(true);

        assertThatThrownBy(() -> instituteService.createInstitute(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Institute code already exists");

        verify(instituteRepository, never()).save(any());
    }

    @Test
    void createInstituteShouldRejectDuplicateEmailAfterNormalization() {
        CreateInstituteRequest request = new CreateInstituteRequest(
                "ABC Institute",
                "ABC001",
                "CONTACT@ABC.COM",
                "9876543210",
                "Hyderabad",
                Status.ACTIVE
        );

        when(instituteRepository.existsByCode("ABC001")).thenReturn(false);
        when(instituteRepository.existsByEmail("contact@abc.com")).thenReturn(true);

        assertThatThrownBy(() -> instituteService.createInstitute(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Institute email already exists");

        verify(instituteRepository, never()).save(any());
    }
}

