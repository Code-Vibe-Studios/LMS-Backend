# Phase 3 R2 Browser Upload Setup

Phase 3 uses presigned R2 `PUT` URLs for direct browser uploads.

If the frontend runs on `http://localhost:3000`, the R2 bucket must have its own CORS policy.
Spring Boot CORS only covers requests to the backend API and does not apply to requests sent directly from the browser to Cloudflare R2.

## Symptom

Browser upload fails with an error similar to:

```text
Access to XMLHttpRequest at 'https://<account>.r2.cloudflarestorage.com/<bucket>/...' from origin 'http://localhost:3000' has been blocked by CORS policy
```

This usually causes the follow-up backend call to `POST /api/v1/teacher/content/{id}/complete-upload` to fail as well, because the object never actually reached R2.

## Required R2 Bucket CORS Policy

Add a CORS rule for the bucket used by `app.storage.r2.bucket`.

Example for local development:

```json
[
  {
    "AllowedOrigins": ["http://localhost:3000"],
    "AllowedMethods": ["PUT", "GET", "HEAD"],
    "AllowedHeaders": ["Content-Type"],
    "ExposeHeaders": ["ETag"],
    "MaxAgeSeconds": 3600
  }
]
```

If the frontend sends extra headers during upload, either remove them or add them to `AllowedHeaders`.

## Frontend Upload Requirements

The presigned upload request should:

- Use the presigned URL returned by `POST /api/v1/teacher/content/upload-init`
- Upload the raw file body with `PUT`
- Send the exact `Content-Type` that was used when the presigned URL was generated
- Avoid sending backend-only headers such as `Authorization`
- Avoid wrapping the file in `multipart/form-data`

Example:

```ts
await fetch(presignedUploadUrl, {
  method: "PUT",
  headers: {
    "Content-Type": file.type,
  },
  body: file,
});
```

## Where This Comes From In The Backend

- Presigned upload URLs are generated in `src/main/java/com/example/lms/storage/service/R2StorageService.java`
- The signed upload expects a `Content-Type` header
- Application CORS is configured in `src/main/java/com/example/lms/security/config/SecurityConfig.java`, but that only affects the backend API origin (`localhost:8080`), not R2
