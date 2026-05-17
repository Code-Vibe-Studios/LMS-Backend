# LMS MANAGER Role API Contract

## Overview

This document defines backend API behavior for the institute-level `MANAGER` role.

- Backend: Spring Boot 3.x
- Auth: JWT Bearer token
- Base API version: `/api/v1`
- Multi-tenant rule: manager can operate **only within their own institute**

---

## Roles in Scope

- `SUPER_ADMIN` (unchanged)
- `INSTITUTE_ADMIN`
- `MANAGER` (new)
- `TEACHER`
- `STUDENT`

`MANAGER` is institute-scoped and treated as institute operator for most institute operations.

---

## Response Format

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
  "errors": {}
}
```

---

## Authentication

## 1) Login (MANAGER supported)

**Endpoint**  
`POST /api/v1/auth/login`

**Request**
```json
{
  "email": "manager@abc.com",
  "password": "Manager@123"
}
```

**Success**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "jwt-token",
    "tokenType": "Bearer",
    "user": {
      "id": 25,
      "firstName": "Maya",
      "lastName": "Manager",
      "email": "manager@abc.com",
      "phone": "9999999001",
      "role": "MANAGER",
      "status": "ACTIVE",
      "institute": {
        "id": 2,
        "name": "ABC Institute",
        "code": "ABC001"
      }
    }
  }
}
```

---

## New API Added

## 2) Create Manager (INSTITUTE_ADMIN only)

**Endpoint**  
`POST /api/v1/institute-admin/managers`

**Authorization**  
`ROLE_INSTITUTE_ADMIN` only

**Request**
```json
{
  "firstName": "Maya",
  "lastName": "Manager",
  "email": "manager@abc.com",
  "phone": "9999999001",
  "password": "Manager@123",
  "status": "ACTIVE"
}
```

**Validation**
- `firstName`: required, max 100
- `lastName`: required, max 100
- `email`: required, valid, max 150, unique
- `phone`: required, must match existing phone validation pattern
- `password`: required, must match existing password policy
- `status`: required (`ACTIVE`/`INACTIVE`)

**Success** (`201 Created`)
```json
{
  "success": true,
  "message": "Manager created successfully",
  "data": {
    "id": 25,
    "firstName": "Maya",
    "lastName": "Manager",
    "email": "manager@abc.com",
    "phone": "9999999001",
    "role": "MANAGER",
    "status": "ACTIVE",
    "institute": {
      "id": 2,
      "name": "ABC Institute",
      "code": "ABC001"
    }
  }
}
```

**Forbidden for manager**
```json
{
  "success": false,
  "message": "Access denied"
}
```

---

## Existing Institute APIs Now Accessible by MANAGER

Manager can access these existing institute-admin routes (same institute scope):

1. `POST /api/v1/institute-admin/teachers`
2. `GET /api/v1/institute-admin/teachers`
3. `PATCH /api/v1/institute-admin/teachers/{id}/status`
4. `POST /api/v1/institute-admin/students`
5. `GET /api/v1/institute-admin/students`
6. `POST /api/v1/institute-admin/courses`
7. `GET /api/v1/institute-admin/courses`
8. `PATCH /api/v1/institute-admin/courses/{id}`
9. `POST /api/v1/institute-admin/batches`
10. `GET /api/v1/institute-admin/batches`
11. Batch membership APIs under `/api/v1/institute-admin/batches/**`:
   - teacher assign/list/remove
   - student assign/list/remove
12. Live class APIs under `/api/v1/institute-admin/live-classes/**`
13. Assessment institute view APIs under `/api/v1/institute-admin/assessments/**`
14. `GET /api/v1/institute-admin/dashboard`

---

## Restricted for MANAGER

Manager must **not** perform:

1. Create manager (`POST /api/v1/institute-admin/managers`)
2. Create institute admin (`POST /api/v1/super-admin/institute-admins`)
3. Access any `SUPER_ADMIN` APIs
4. Cross-institute operations (all institute data access is tenant-scoped)

---

## Tenant Isolation Rules

1. Manager institute is resolved from JWT/authenticated user context.
2. Manager cannot operate on users/batches/courses/live classes from other institutes.
3. Cross-institute attempt returns forbidden response.

---

## Frontend Notes

1. Use same institute-admin operational screens for manager where allowed.
2. Hide manager/admin-management actions for manager users.
3. Do not send institute-switching IDs for manager actions.
4. Handle `403 Access denied` and `403/404` tenant-scope failures gracefully.

---

## Quick curl Samples

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"manager@abc.com","password":"Manager@123"}'
```

```bash
curl -X POST http://localhost:8080/api/v1/institute-admin/teachers \
  -H "Authorization: Bearer <MANAGER_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Tina","lastName":"Roy","email":"tina.roy@abc.com","phone":"9999999002","password":"Teacher@123","status":"ACTIVE"}'
```

```bash
curl -X POST http://localhost:8080/api/v1/institute-admin/managers \
  -H "Authorization: Bearer <MANAGER_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Blocked","lastName":"Manager","email":"blocked@abc.com","phone":"9999999010","password":"Manager@123","status":"ACTIVE"}'
```
