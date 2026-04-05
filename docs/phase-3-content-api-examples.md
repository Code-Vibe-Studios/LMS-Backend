# Phase 3 Content API Examples

## Upload Init

Canonical backend field names:

```bash
curl --request POST 'http://localhost:8080/api/v1/teacher/content/upload-init' \
  --header 'Authorization: Bearer <teacher-jwt>' \
  --header 'Content-Type: application/json' \
  --data '{
    "batchId": 10,
    "courseId": 4,
    "title": "Spring Security Deep Dive",
    "description": "Recorded session for batch 10",
    "originalFileName": "spring-security-deep-dive.mp4",
    "mimeType": "video/mp4",
    "fileSize": 104857600,
    "orderIndex": 1,
    "status": "PUBLISHED"
  }'
```

Image upload example:

```bash
curl --request POST 'http://localhost:8080/api/v1/teacher/content/upload-init' \
  --header 'Authorization: Bearer <teacher-jwt>' \
  --header 'Content-Type: application/json' \
  --data '{
    "batchId": 10,
    "courseId": 4,
    "title": "Whiteboard Snapshot",
    "description": "Reference image for the class",
    "originalFileName": "whiteboard.png",
    "mimeType": "image/png",
    "fileSize": 2097152,
    "status": "DRAFT"
  }'
```

Document upload example:

```bash
curl --request POST 'http://localhost:8080/api/v1/teacher/content/upload-init' \
  --header 'Authorization: Bearer <teacher-jwt>' \
  --header 'Content-Type: application/json' \
  --data '{
    "batchId": 10,
    "courseId": 4,
    "title": "Module 1 Slides",
    "description": "Presentation handout",
    "originalFileName": "module-1.pptx",
    "mimeType": "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "fileSize": 3145728,
    "status": "DRAFT"
  }'
```

Frontend-compatible aliases also work:

```bash
curl --request POST 'http://localhost:8080/api/v1/teacher/content/upload-init' \
  --header 'Authorization: Bearer <teacher-jwt>' \
  --header 'Content-Type: application/json' \
  --data '{
    "batchId": 10,
    "courseId": 4,
    "title": "Spring Security Deep Dive",
    "description": "Recorded session for batch 10",
    "fileName": "spring-security-deep-dive.mp4",
    "fileType": "video/mp4",
    "size": 104857600
  }'
```

Allowed MIME families and types:
- `video/*`
- `image/*`
- `application/pdf`
- `application/msword`
- `application/vnd.ms-powerpoint`
- `application/vnd.ms-excel`
- `application/vnd.openxmlformats-officedocument.*`
- `text/plain`
- `application/zip`

Rejected examples:
- `application/x-msdownload`
- `text/javascript`
- `application/java-archive`

Size limits:
- `VIDEO`: 500MB
- `IMAGE`: 10MB
- `DOCUMENT`: 20MB

## Complete Upload

Use the `contentId` returned by `upload-init` in the path. The direct browser upload to the presigned R2 URL must send the exact `Content-Type` header returned in `requiredHeaders`.

```bash
curl --request POST 'http://localhost:8080/api/v1/teacher/content/25/complete-upload' \
  --header 'Authorization: Bearer <teacher-jwt>' \
  --header 'Content-Type: application/json' \
  --data '{
    "durationSeconds": 1800,
    "thumbnailUrl": "https://cdn.example.com/content/thumb-25.jpg"
  }'
```

## Teacher List Content

Returns finalized, non-deleted content for batches assigned to the authenticated teacher:

```bash
curl --request GET 'http://localhost:8080/api/v1/teacher/content?batchId=10&courseId=4&status=PUBLISHED&page=0&size=20' \
  --header 'Authorization: Bearer <teacher-jwt>'
```

## Student List Content

Returns only `PUBLISHED` and finalized content for the authenticated student's assigned batches:

```bash
curl --request GET 'http://localhost:8080/api/v1/student/content?batchId=10&page=0&size=20' \
  --header 'Authorization: Bearer <student-jwt>'
```

## Student Access URL

```bash
curl --request GET 'http://localhost:8080/api/v1/student/content/25/access-url' \
  --header 'Authorization: Bearer <student-jwt>'
```
