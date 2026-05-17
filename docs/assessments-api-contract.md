# Assessments API Contract

## Base
- Base URL: `/api/v1`
- Auth: `Authorization: Bearer <JWT>`
- Roles: `TEACHER`, `STUDENT`, `INSTITUTE_ADMIN`, `MANAGER`

## Standard Response
```json
{
  "success": true,
  "message": "Operation successful",
  "data": {}
}
```

## Teacher APIs

### Create Assessment
- `POST /teacher/assessments`
- Body: `CreateAssessmentRequest`

### List Assessments
- `GET /teacher/assessments`
- Query: `courseId`, `batchId`, `status`, `assessmentType`, `fromDate`, `toDate`, `search`, `page`, `size`

### Get Assessment
- `GET /teacher/assessments/{assessmentId}`

### Update Assessment
- `PUT /teacher/assessments/{assessmentId}`
- Body: `UpdateAssessmentRequest`

### Publish Assessment
- `POST /teacher/assessments/{assessmentId}/publish`
- Body (optional): `PublishAssessmentRequest`

### Close Assessment
- `POST /teacher/assessments/{assessmentId}/close`
- Body (optional): `CloseAssessmentRequest`

### Archive Assessment
- `POST /teacher/assessments/{assessmentId}/archive`

### Duplicate Assessment
- `POST /teacher/assessments/{assessmentId}/duplicate`

### Add Question
- `POST /teacher/assessments/{assessmentId}/questions`
- Body: `CreateAssessmentQuestionRequest`

### Update Question
- `PUT /teacher/questions/{questionId}?assessmentId={assessmentId}`
- Body: `UpdateQuestionRequest`

### Delete Question
- `DELETE /teacher/questions/{questionId}?assessmentId={assessmentId}`

### Reorder Questions
- `PUT /teacher/assessments/{assessmentId}/questions/reorder`
- Body: `ReorderAssessmentQuestionsRequest`

### List Submissions
- `GET /teacher/assessments/{assessmentId}/submissions`

### Get Submission By Attempt
- `GET /teacher/assessment-attempts/{attemptId}`

### Evaluate Submission
- `POST /teacher/assessment-attempts/{attemptId}/evaluate`
- Body: `EvaluationRequest`

### Publish Single Result
- `POST /teacher/results/{attemptId}/publish`
- Body (optional): `PublishResultRequest`

### Bulk Publish Results
- `POST /teacher/assessments/{assessmentId}/results/bulk-publish`
- Body (optional): `BulkPublishResultsRequest`

### Teacher Analytics
- `GET /teacher/assessments/{assessmentId}/analytics`

### Email Notifications
- `GET /teacher/assessments/{assessmentId}/email-notifications`
- `POST /teacher/assessments/{assessmentId}/send-reminder`
- Body (optional): `EmailNotificationRequest`

## Student APIs

### List Available Assessments
- `GET /student/assessments`

### Get Assessment Detail
- `GET /student/assessments/{assessmentId}`

### Start Attempt
- `POST /student/assessments/{assessmentId}/start`

### Save One Answer
- `POST /student/attempts/{attemptId}/save-answer`
- Body: `SaveAnswerRequest`

### Submit Attempt
- `POST /student/attempts/{attemptId}/submit`

### Get Result By Attempt
- `GET /student/results/{attemptId}`

## Institute Admin / Manager Analytics

### Institute Analytics Summary
- `GET /institute-admin/assessments/analytics`

### Manager Analytics Summary
- `GET /manager/assessments/analytics`

### Assessment Analytics Detail
- `GET /institute-admin/assessments/{assessmentId}/analytics`

## Key DTOs
- `CreateAssessmentRequest`
- `UpdateAssessmentRequest`
- `PublishAssessmentRequest`
- `CloseAssessmentRequest`
- `CreateQuestionRequest`
- `UpdateQuestionRequest`
- `SaveAnswerRequest`
- `EvaluationRequest`
- `PublishResultRequest`
- `BulkPublishResultsRequest`
- `EmailNotificationRequest`
- `EmailNotificationResponse`
