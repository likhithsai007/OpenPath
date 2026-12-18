package com.openpath.service;

import com.openpath.dto.analytics.AccessibilityReportResponse;
import com.openpath.entity.enums.EnrollmentStatus;
import com.openpath.entity.enums.ProgressStatus;
import com.openpath.entity.enums.ResourceStatus;
import com.openpath.entity.enums.ReviewDecision;
import com.openpath.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnalyticsService {
    private final LearningResourceRepository resourceRepository;
    private final AccessibilityReviewRepository reviewRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ProgressRepository progressRepository;
    private final ResourceViewEventRepository viewRepository;

    @Transactional(readOnly = true)
    public AccessibilityReportResponse accessibility(LocalDate from, LocalDate to) {
        LocalDateTime start = (from == null ? LocalDate.now().minusYears(1) : from).atStartOfDay();
        LocalDateTime end = (to == null ? LocalDate.now().plusDays(1) : to.plusDays(1)).atStartOfDay();
        long published = resourceRepository.countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(ResourceStatus.PUBLISHED, start, end);
        long low = resourceRepository.countByStatusAndLowBandwidthTrueAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(ResourceStatus.PUBLISHED, start, end);
        long verified = reviewRepository.countByDecisionAndReviewedAtGreaterThanEqualAndReviewedAtLessThan(ReviewDecision.APPROVED, start, end);
        long starts = enrollmentRepository.countByEnrolledAtGreaterThanEqualAndEnrolledAtLessThan(start, end);
        long completions = enrollmentRepository.countByStatusAndEnrolledAtGreaterThanEqualAndEnrolledAtLessThan(EnrollmentStatus.COMPLETED, start, end);
        long views = viewRepository.countByViewedAtBetween(start, end);
        Map<String, Long> languages = new LinkedHashMap<>();
        resourceRepository.countByLanguage(ResourceStatus.PUBLISHED, start, end).forEach(row -> languages.put(String.valueOf(row[0]), ((Number) row[1]).longValue()));
        Map<String, Long> formats = new LinkedHashMap<>();
        resourceRepository.countByFormat(ResourceStatus.PUBLISHED, start, end).forEach(row -> formats.put(String.valueOf(row[0]), ((Number) row[1]).longValue()));
        double coverage = published == 0 ? 0 : Math.round((low * 10000.0 / published)) / 100.0;
        return new AccessibilityReportResponse(published, low, coverage, verified, starts, completions, views, languages, formats);
    }
}
