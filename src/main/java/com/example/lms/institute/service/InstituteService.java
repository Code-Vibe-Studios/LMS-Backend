package com.example.lms.institute.service;

import com.example.lms.common.enums.Status;
import com.example.lms.common.exception.BadRequestException;
import com.example.lms.common.exception.ConflictException;
import com.example.lms.common.exception.ResourceNotFoundException;
import com.example.lms.common.util.InstituteCodeNormalizer;
import com.example.lms.institute.dto.CreateInstituteRequest;
import com.example.lms.institute.dto.InstituteResponse;
import com.example.lms.institute.dto.PaginatedInstituteResponse;
import com.example.lms.institute.dto.UpdateInstituteStatusRequest;
import com.example.lms.institute.entity.Institute;
import com.example.lms.institute.mapper.InstituteMapper;
import com.example.lms.institute.repository.InstituteRepository;
import com.example.lms.institute.specification.InstituteSpecification;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional
public class InstituteService {

    private final InstituteRepository instituteRepository;
    private final InstituteMapper instituteMapper;

    public InstituteResponse createInstitute(CreateInstituteRequest request) {
        String normalizedCode = InstituteCodeNormalizer.normalize(request.code());
        if (!StringUtils.hasText(normalizedCode)) {
            throw new BadRequestException("Institute code is invalid");
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);

        if (instituteRepository.existsByCode(normalizedCode)) {
            throw new ConflictException("Institute code already exists");
        }
        if (instituteRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Institute email already exists");
        }

        Institute institute = instituteMapper.toEntity(request, normalizedCode, normalizedEmail);
        return instituteMapper.toResponse(instituteRepository.save(institute));
    }

    @Transactional(readOnly = true)
    public PaginatedInstituteResponse getInstitutes(int page, int size, String search, Status status) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = instituteRepository.findAll(InstituteSpecification.search(search, status), pageable);
        return instituteMapper.toPaginatedResponse(result);
    }

    @Transactional(readOnly = true)
    public InstituteResponse getInstitute(Long id) {
        return instituteMapper.toResponse(getInstituteEntity(id));
    }

    public InstituteResponse updateStatus(Long id, UpdateInstituteStatusRequest request) {
        Institute institute = getInstituteEntity(id);
        institute.setStatus(request.status());
        return instituteMapper.toResponse(instituteRepository.save(institute));
    }

    @Transactional(readOnly = true)
    public Institute getInstituteEntity(Long instituteId) {
        return instituteRepository.findById(instituteId)
                .orElseThrow(() -> new ResourceNotFoundException("Institute not found"));
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return instituteRepository.count();
    }

    @Transactional(readOnly = true)
    public long countByStatus(Status status) {
        return instituteRepository.countByStatus(status);
    }
}

