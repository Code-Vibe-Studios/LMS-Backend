# Cloudflare R2 Storage API Contract (LMS Backend)

## 1) Root Cause Analysis (for current CORS failure)

Most `No 'Access-Control-Allow-Origin'` failures for R2 signed uploads come from one or more of:

1. Missing/incorrect bucket CORS on R2 (origin/method/header mismatch).
2. Frontend sending headers that were not allowed in R2 CORS preflight.
3. Frontend sending different `Content-Type` than the value used while signing PUT URL.
4. Signed URL used after expiry.
5. Backend returning signed URL for a key outside tenant/institute scope.

In this backend update:

- R2 signed URL generation now returns explicit HTTP method + required signed headers.
- Object key validation is enforced for institute/course/batch path segments.
- Tenant and role checks are enforced before issuing signed URLs.
- Upload completion validates object presence (`HEAD`) and metadata before persistence.

---

## 2) Exact Cloudflare R2 Bucket CORS JSON

Use this exact JSON in R2 bucket CORS:

```json
[
  {
    "AllowedOrigins": [
      "https://lms.codevibestudios.com"
    ],
    "AllowedMethods": [
      "GET",
      "PUT",
      "POST",
      "HEAD"
    ],
    "AllowedHeaders": [
      "*",
      "Authorization",
      "Content-Type",
      "x-amz-date",
      "x-amz-content-sha256",
      "x-amz-security-token"
    ],
    "ExposeHeaders": [
      "ETag"
    ],
    "MaxAgeSeconds": 3600
  }
]
```

### Where to configure in Cloudflare

1. Cloudflare Dashboard -> **R2** -> **Bucket** (`lms`)
2. **Settings / CORS Policy**
3. Paste JSON and save.

### Verify CORS policy

```bash
curl -i -X OPTIONS "SIGNED_PUT_URL" \
  -H "Origin: https://lms.codevibestudios.com" \
  -H "Access-Control-Request-Method: PUT" \
  -H "Access-Control-Request-Headers: content-type"
```

Expected headers include:

- `Access-Control-Allow-Origin: https://lms.codevibestudios.com`
- `Access-Control-Allow-Methods` containing `PUT`

---

## 3) Spring Security CORS (production-safe)

Backend CORS allows:

- explicit origins from `app.cors.allowed-origins`
- `OPTIONS` preflight
- no wildcard origin for production
- JWT auth flow unchanged

Configured methods include: `GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS`.

---

## 4) Storage Path Policy

### Course Content (enforced)

`institutes/{instituteId}/courses/{courseId}/batches/{batchId}/content/{contentId}/filename`

### Live Class Recording (enforced)

`institutes/{instituteId}/courses/{courseId}/batches/{batchId}/sessions/{sessionId}/recordings/filename`

---

## 5) New/Updated APIs

Base path: `/api/v1/storage`

All endpoints require JWT.

## 5.1 Generate Signed Upload URL (Teacher)

`POST /api/v1/storage/upload-url`

Role: `TEACHER`

Request:

```json
{
  "contentId": 1001,
  "mimeType": "video/mp4",
  "fileSize": 734003200
}
```

Response:

```json
{
  "success": true,
  "message": "Signed upload URL generated successfully",
  "data": {
    "contentId": 1001,
    "objectKey": "institutes/1/courses/10/batches/20/content/1001/uuid-week1.mp4",
    "uploadUrl": "https://...",
    "method": "PUT",
    "requiredHeaders": {
      "content-type": "video/mp4"
    },
    "expirySeconds": 900,
    "expiresAt": "2026-05-17T09:10:00Z"
  }
}
```

Important: frontend must send exactly the same `Content-Type` as signed.

## 5.2 Generate Signed Download URL

`POST /api/v1/storage/download-url`

Roles: authenticated users (role checks are resource-specific and tenant-scoped).

Request:

```json
{
  "resourceType": "COURSE_CONTENT",
  "resourceId": 1001
}
```

or

```json
{
  "resourceType": "LIVE_CLASS_RECORDING",
  "resourceId": 501
}
```

Response:

```json
{
  "success": true,
  "message": "Signed download URL generated successfully",
  "data": {
    "resourceType": "COURSE_CONTENT",
    "resourceId": 1001,
    "objectKey": "institutes/1/courses/10/batches/20/content/1001/uuid-week1.mp4",
    "downloadUrl": "https://...",
    "method": "GET",
    "requiredHeaders": {},
    "expirySeconds": 300,
    "expiresAt": "2026-05-17T09:05:00Z"
  }
}
```

## 5.3 Upload Completion (Metadata Persistence + Object Validation)

`POST /api/v1/storage/upload-complete`

Roles: `INSTITUTE_ADMIN`, `MANAGER`, `TEACHER`

Request:

```json
{
  "resourceType": "COURSE_CONTENT",
  "resourceId": 1001,
  "storageKey": "institutes/1/courses/10/batches/20/content/1001/uuid-week1.mp4",
  "originalFileName": "week1.mp4",
  "mimeType": "video/mp4",
  "size": 734003200
}
```

Response:

```json
{
  "success": true,
  "message": "Upload completed successfully",
  "data": {
    "id": 77,
    "instituteId": 1,
    "courseId": 10,
    "batchId": 20,
    "uploadedBy": 45,
    "originalFileName": "week1.mp4",
    "storageKey": "institutes/1/courses/10/batches/20/content/1001/uuid-week1.mp4",
    "mimeType": "video/mp4",
    "size": 734003200,
    "uploadedAt": "2026-05-17T09:01:30Z"
  }
}
```

---

## 6) Existing APIs still available

### Course Content

- `POST /api/v1/teacher/content/upload-init`
- `POST /api/v1/teacher/content/{id}/complete-upload`
- `GET /api/v1/student/content/{id}/access-url`

### Recordings

- `GET /api/v1/student/recordings/{recordingId}/playback-url`

These continue to work and now benefit from stricter key validation and metadata persistence.

---

## 7) Video Streaming Notes (HTML5)

For playback:

1. Use signed `GET` URL directly in `<video src="...">`.
2. Do not sign `Range` header.
3. Browser will send range requests; R2 handles partial content for media objects.

---

## 8) Error Behavior

Standard API error wrapper is used:

```json
{
  "success": false,
  "message": "Validation failed",
  "errors": {
    "field": "error"
  },
  "timestamp": "2026-05-17T09:00:00Z"
}
```

Common errors:

- invalid key/path structure
- cross-institute access attempt
- unauthorized role for requested resource
- object not found in R2
- mime/size mismatch during completion
- expired signed URL (at R2 request time)

