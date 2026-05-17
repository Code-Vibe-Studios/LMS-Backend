# LMS Profile API Contract

This contract is for the shared authenticated profile module used by:
- `SUPER_ADMIN`
- `INSTITUTE_ADMIN`
- `MANAGER`
- `TEACHER`
- `STUDENT`

Base path: `/api/v1/profile`  
Auth: `Authorization: Bearer <JWT_TOKEN>` required for all endpoints.

## 1) Get My Profile

**Endpoint**  
`GET /api/v1/profile/me`

**Purpose**  
Fetch currently authenticated user's profile.

**Request body**  
None

**Success response** (`200 OK`)
```json
{
  "success": true,
  "message": "Profile fetched successfully",
  "data": {
    "id": 185,
    "firstName": "Ivy",
    "lastName": "Admin",
    "email": "ivy.admin@abc.com",
    "phone": "9999999990",
    "role": "INSTITUTE_ADMIN",
    "status": "ACTIVE",
    "instituteId": 1,
    "instituteName": "ABC Institute",
    "createdAt": "2026-05-16T16:22:20.000Z",
    "updatedAt": "2026-05-16T16:22:20.000Z"
  }
}
```

## 2) Update My Profile

**Endpoint**  
`PUT /api/v1/profile/me`

**Purpose**  
Update only current user's name fields.

**Request body**
```json
{
  "firstName": "Ivy",
  "lastName": "Thomas"
}
```

**Validation**
- `firstName`: required, max 100 chars, trimmed
- `lastName`: required, max 100 chars, trimmed

**Not editable via this API**
- `email`
- `phone`
- `role`
- `status`
- `instituteId`
- `password`

**Success response** (`200 OK`)
```json
{
  "success": true,
  "message": "Profile updated successfully",
  "data": {
    "id": 185,
    "firstName": "Ivy",
    "lastName": "Thomas",
    "email": "ivy.admin@abc.com",
    "phone": "9999999990",
    "role": "INSTITUTE_ADMIN",
    "status": "ACTIVE",
    "instituteId": 1,
    "instituteName": "ABC Institute",
    "createdAt": "2026-05-16T16:22:20.000Z",
    "updatedAt": "2026-05-16T16:25:10.000Z"
  }
}
```

## 3) Change My Password

**Endpoint**  
`PUT /api/v1/profile/change-password`

**Purpose**  
Change current user's password after verifying existing password.

**Request body**
```json
{
  "currentPassword": "OldPass@123",
  "newPassword": "NewPass@123",
  "confirmPassword": "NewPass@123"
}
```

**Validation**
- `currentPassword`: required
- `newPassword`: required
- `confirmPassword`: required
- `newPassword` and `confirmPassword` must match
- `newPassword` must follow password policy:  
  at least 1 uppercase, 1 lowercase, 1 number, 1 special char, length 8-64
- `currentPassword` must match stored BCrypt password
- `newPassword` must not be same as current password

**Success response** (`200 OK`)
```json
{
  "success": true,
  "message": "Password changed successfully"
}
```

## Response Wrapper Format

### Success
```json
{
  "success": true,
  "message": "string",
  "data": {}
}
```

### Error
```json
{
  "success": false,
  "message": "string",
  "errors": {
    "field": "validation message"
  },
  "timestamp": "2026-05-16T16:25:10.000Z"
}
```

## Error Cases

1. `401 Unauthorized`
- Missing/invalid/expired JWT

2. `404 Not Found`
- Authenticated user no longer exists (`"User not found"`)

3. `400 Bad Request`
- Validation errors (`"Validation failed"`)
- `"Current password is incorrect"`
- `"New password and confirm password do not match"`
- `"New password cannot be same as current password"`

## Frontend Integration Notes

1. Do not send `userId` in path/query/body for profile operations.
2. Use only JWT context to identify the user.
3. Do not expect password/hash in any response.
4. Send only `firstName` and `lastName` for profile update.
5. `email` and `phone` are read-only values returned for display.
