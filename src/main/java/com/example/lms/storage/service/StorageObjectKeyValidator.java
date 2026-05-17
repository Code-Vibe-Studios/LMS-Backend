package com.example.lms.storage.service;

import com.example.lms.common.exception.ValidationException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class StorageObjectKeyValidator {

    private static final Pattern COURSE_CONTENT_KEY_PATTERN = Pattern.compile(
            "^institutes/(?<instituteId>\\d+)/courses/(?<courseId>\\d+)/batches/(?<batchId>\\d+)/content/(?<contentId>\\d+)/[^/]+$");
    private static final Pattern RECORDING_KEY_PATTERN = Pattern.compile(
            "^institutes/(?<instituteId>\\d+)/courses/(?<courseId>\\d+)/batches/(?<batchId>\\d+)/sessions/(?<sessionId>\\d+)/recordings/[^/]+$");

    public void validateCourseContentKey(
            String objectKey,
            Long instituteId,
            Long courseId,
            Long batchId,
            Long contentId) {
        Matcher matcher = match(COURSE_CONTENT_KEY_PATTERN, objectKey);
        assertSegment("instituteId", instituteId, matcher.group("instituteId"));
        assertSegment("courseId", courseId, matcher.group("courseId"));
        assertSegment("batchId", batchId, matcher.group("batchId"));
        assertSegment("contentId", contentId, matcher.group("contentId"));
    }

    public void validateRecordingKey(
            String objectKey,
            Long instituteId,
            Long courseId,
            Long batchId,
            Long sessionId) {
        Matcher matcher = match(RECORDING_KEY_PATTERN, objectKey);
        assertSegment("instituteId", instituteId, matcher.group("instituteId"));
        assertSegment("courseId", courseId, matcher.group("courseId"));
        assertSegment("batchId", batchId, matcher.group("batchId"));
        assertSegment("sessionId", sessionId, matcher.group("sessionId"));
    }

    private Matcher match(Pattern pattern, String objectKey) {
        if (!StringUtils.hasText(objectKey)) {
            throw new ValidationException("Storage object key is required");
        }
        Matcher matcher = pattern.matcher(objectKey.trim());
        if (!matcher.matches()) {
            throw new ValidationException("Storage object key does not match expected path structure");
        }
        return matcher;
    }

    private void assertSegment(String segmentName, Long expected, String actual) {
        if (expected == null) {
            throw new ValidationException("Expected " + segmentName + " is missing");
        }
        if (!expected.toString().equals(actual)) {
            throw new ValidationException("Storage object key segment mismatch for " + segmentName);
        }
    }
}
