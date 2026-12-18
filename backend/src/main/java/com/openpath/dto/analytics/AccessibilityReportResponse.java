package com.openpath.dto.analytics;

import java.util.Map;

public record AccessibilityReportResponse(long publishedResources, long lowBandwidthResources,
                                          double lowBandwidthCoveragePercent, long verifiedAccessibilityReviews,
                                          long pathStarts, long pathCompletions, long resourceViews,
                                          Map<String, Long> publishedByLanguage,
                                          Map<String, Long> publishedByFormat) {}
