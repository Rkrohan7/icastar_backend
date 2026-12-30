# Job Management APIs Documentation

This document provides comprehensive API documentation for the job management system with Postman curl commands for testing.

## Base URL
```
http://localhost:8080
```

## Authentication
Most APIs require Bearer token authentication. Include the token in the Authorization header:
```
Authorization: Bearer <your-jwt-token>
```

---

## 1. Get All Jobs with Filters and Pagination

### Endpoint
```
GET /api/jobs
```

### Parameters
- `searchTerm` (optional): Search in job title, description, or requirements
- `jobType` (optional): Filter by job type (FULL_TIME, PART_TIME, CONTRACT, FREELANCE, INTERNSHIP, PROJECT_BASED)
- `experienceLevel` (optional): Filter by experience level (ENTRY_LEVEL, MID_LEVEL, SENIOR_LEVEL, EXPERT_LEVEL)
- `status` (default: `ACTIVE`): Filter by job status (DRAFT, ACTIVE, PAUSED, CLOSED, CANCELLED). Non-admin/non-recruiter users only receive ACTIVE jobs.
- `minPay` (optional): Minimum pay range
- `maxPay` (optional): Maximum pay range
- `location` (optional): Filter by location
- `isRemote` (optional): Filter remote jobs (true/false)
- `isUrgent` (optional): Filter urgent jobs (true/false)
- `isFeatured` (optional): Filter featured jobs (true/false)
- `skills` (optional): Comma-separated list of required skills
- `page` (default: 0): Page number (0-based)
- `size` (default: 12): Page size
- `sortBy` (default: "createdAt"): Sort field
- `sortDir` (default: "desc"): Sort direction (asc/desc)

### Postman Curl Commands

#### Basic Get All Jobs
```bash
curl -X GET "http://localhost:8080/api/jobs" \
  -H "Content-Type: application/json"
```

#### Get Active Jobs with Pagination
```bash
curl -X GET "http://localhost:8080/api/jobs?page=0&size=12&status=ACTIVE&sortBy=createdAt&sortDir=desc" \
  -H "Content-Type: application/json"
```

Active job pagination totals include only active jobs that have no application
deadline or whose deadline has not passed. Inactive and deleted jobs, expired
jobs, and jobs from inactive recruiters are excluded from both the page and
`totalElements`.

#### Get Jobs with Filters
```bash
curl -X GET "http://localhost:8080/api/jobs?searchTerm=actor&jobType=FULL_TIME&location=Mumbai&page=0&size=10" \
  -H "Content-Type: application/json"
```

#### Get Remote Jobs Only
```bash
curl -X GET "http://localhost:8080/api/jobs?isRemote=true&page=0&size=20" \
  -H "Content-Type: application/json"
```

#### Get Jobs by Pay Range
```bash
curl -X GET "http://localhost:8080/api/jobs?minPay=50000&maxPay=100000&page=0&size=10" \
  -H "Content-Type: application/json"
```

#### Get Jobs by Skills
```bash
curl -X GET "http://localhost:8080/api/jobs?skills=acting,dancing,singing&page=0&size=10" \
  -H "Content-Type: application/json"
```

---

## 2. Get Job by ID

### Endpoint
```
GET /api/jobs/{id}
```

### Postman Curl Command
```bash
curl -X GET "http://localhost:8080/api/jobs/1" \
  -H "Content-Type: application/json"
```

---

## 3. Apply for Job

### Endpoint
```
POST /api/applications
```

### Request Body
```json
{
  "jobId": 1,
  "coverLetter": "I am very interested in this role...",
  "expectedSalary": 75000,
  "availabilityDate": "2024-01-15",
  "portfolioUrl": "https://example.com/portfolio",
  "resumeUrl": "https://example.com/resume.pdf",
  "demoReelUrl": "https://example.com/demo.mp4"
}
```

### Postman Curl Command
```bash
curl -X POST "http://localhost:8080/api/applications" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>" \
  -d '{
    "jobId": 1,
    "coverLetter": "I am very interested in this role and believe I would be a great fit.",
    "expectedSalary": 75000,
    "availabilityDate": "2024-01-15",
    "portfolioUrl": "https://example.com/portfolio",
    "resumeUrl": "https://example.com/resume.pdf",
    "demoReelUrl": "https://example.com/demo.mp4"
  }'
```

---

## 4. Get User Applications with Filters

### Endpoint
```
GET /api/applications/my-applications
```

### Parameters
- `page` (default: 0): Page number
- `size` (default: 10): Page size
- `status` (optional): Filter by application status (APPLIED, REVIEWED, SHORTLISTED, INTERVIEW_SCHEDULED, HIRED, REJECTED, WITHDRAWN)
- `jobTitle` (optional): Search by job title
- `companyName` (optional): Search by company name
- `sortBy` (default: "appliedAt"): Sort field
- `sortDir` (default: "desc"): Sort direction

### Postman Curl Commands

#### Get All My Applications
```bash
curl -X GET "http://localhost:8080/api/applications/my-applications" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

#### Get Applications by Status
```bash
curl -X GET "http://localhost:8080/api/applications/my-applications?status=APPLIED&page=0&size=10" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

#### Search Applications by Job Title
```bash
curl -X GET "http://localhost:8080/api/applications/my-applications?jobTitle=actor&page=0&size=10" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

#### Search Applications by Company
```bash
curl -X GET "http://localhost:8080/api/applications/my-applications?companyName=ABC%20Studios&page=0&size=10" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

---

## 5. Bookmark Job

### Endpoint
```
POST /api/bookmarks/{jobId}
```

### Request Body (Optional)
```json
{
  "notes": "Interesting role for future reference"
}
```

### Postman Curl Commands

#### Bookmark Job (Simple)
```bash
curl -X POST "http://localhost:8080/api/bookmarks/1" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

#### Bookmark Job with Notes
```bash
curl -X POST "http://localhost:8080/api/bookmarks/1" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>" \
  -d '{
    "notes": "Interesting role for future reference"
  }'
```

---

## 6. Get Bookmarked Jobs with Filters

### Endpoint
```
GET /api/bookmarks
```

### Parameters
- `page` (default: 0): Page number
- `size` (default: 10): Page size
- `activeOnly` (default: true): Show only active jobs
- `jobTitle` (optional): Search by job title
- `companyName` (optional): Search by company name
- `jobType` (optional): Filter by job type
- `location` (optional): Filter by location
- `sortBy` (default: "bookmarkedAt"): Sort field
- `sortDir` (default: "desc"): Sort direction

### Postman Curl Commands

#### Get All My Bookmarks
```bash
curl -X GET "http://localhost:8080/api/bookmarks" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

#### Get Bookmarks with Filters
```bash
curl -X GET "http://localhost:8080/api/bookmarks?jobTitle=actor&location=Mumbai&page=0&size=10" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

#### Get Bookmarks by Job Type
```bash
curl -X GET "http://localhost:8080/api/bookmarks?jobType=FULL_TIME&page=0&size=10" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

---

## 7. Additional Job APIs

### Get Remote Jobs
```bash
curl -X GET "http://localhost:8080/api/jobs/remote" \
  -H "Content-Type: application/json"
```

### Get Featured Jobs
```bash
curl -X GET "http://localhost:8080/api/jobs/featured" \
  -H "Content-Type: application/json"
```

### Get Urgent Jobs
```bash
curl -X GET "http://localhost:8080/api/jobs/urgent" \
  -H "Content-Type: application/json"
```

### Search Jobs
```bash
curl -X GET "http://localhost:8080/api/jobs/search?q=actor&page=0&size=10" \
  -H "Content-Type: application/json"
```

### Get Jobs by Location
```bash
curl -X GET "http://localhost:8080/api/jobs/location/Mumbai" \
  -H "Content-Type: application/json"
```

### Get Jobs by Type
```bash
curl -X GET "http://localhost:8080/api/jobs/type/FULL_TIME" \
  -H "Content-Type: application/json"
```

### Get Jobs by Skill
```bash
curl -X GET "http://localhost:8080/api/jobs/skill/acting" \
  -H "Content-Type: application/json"
```

---

## 8. Bookmark Management APIs

### Remove Bookmark
```bash
curl -X DELETE "http://localhost:8080/api/bookmarks/1" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

### Remove Bookmark by Job ID
```bash
curl -X DELETE "http://localhost:8080/api/bookmarks/job/1" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

### Check if Job is Bookmarked
```bash
curl -X GET "http://localhost:8080/api/bookmarks/check/1" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

### Get Bookmark Statistics
```bash
curl -X GET "http://localhost:8080/api/bookmarks/stats" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

---

## 9. Application Management APIs

### Get Application by ID
```bash
curl -X GET "http://localhost:8080/api/applications/1" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

### Check Application Status for Job
```bash
curl -X GET "http://localhost:8080/api/applications/check/1" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

### Withdraw Application
```bash
curl -X POST "http://localhost:8080/api/applications/1/withdraw" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your-jwt-token>"
```

---

## Response Format

All APIs return responses in the following format:

### Success Response
```json
{
  "success": true,
  "data": [...],
  "totalElements": 100,
  "totalPages": 10,
  "currentPage": 0,
  "size": 10
}
```

### Error Response
```json
{
  "success": false,
  "message": "Error message",
  "error": "Detailed error information"
}
```

---

## Authentication

Sign in with an email address and password to receive a JWT. Sign-in does not
send an email OTP; email OTP verification is used for signup only.

```bash
curl -X POST "http://localhost:8080/api/auth/login" \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "password"
  }'
```

Use the token from the login response as `<your-jwt-token>` in the authenticated
curl commands below. Signup continues to use the registration verification
endpoints documented in the README.

---

## Artist Profile Photos (Front, Left, Right)

Each image is uploaded independently. Request a presigned URL, PUT the image bytes to
`presignedUrl` using the same `Content-Type` supplied in the request, then save the returned
`fileUrl` with `PUT /api/artists/profile`. The photo URLs are stored in separate columns;
omitted fields are left unchanged.

### Generate a presigned URL

`POST /api/upload/presigned-url` (authenticated):

```json
{
  "fileName": "front.jpg",
  "fileType": "image/jpeg",
  "fileSize": 2400000,
  "uploadType": "PROFILE_PHOTO",
  "photoType": "FRONT"
}
```

`photoType` must be `FRONT`, `LEFT`, or `RIGHT`. Allowed image types are JPEG/JPG, PNG,
and WebP; each image must be no larger than 5 MB. Upload the bytes directly to S3 using
the returned `presignedUrl` and the same `Content-Type`.

### Save one or more uploaded image URLs

`PUT /api/artists/profile` (authenticated), with any subset of:

```json
{
  "rightProfilePhoto": "https://icastar-uploads.s3.ap-south-1.amazonaws.com/profiles/123/right_1234567890.jpg"
}
```

The artist profile responses include `frontProfilePhoto`, `leftProfilePhoto`, and
`rightProfilePhoto`, including `null` for images that have not been uploaded.

---

## Testing Notes

1. **Base URL**: Update the base URL if your application runs on a different port
2. **Authentication**: Ensure you have a valid JWT token for protected endpoints
3. **Pagination**: Use `page` and `size` parameters for pagination
4. **Filtering**: Combine multiple filter parameters for refined searches
5. **Sorting**: Use `sortBy` and `sortDir` parameters for custom sorting

All APIs support comprehensive filtering, pagination, and search capabilities as requested.

## Workshop APIs

The workshop endpoints are available under the `/api` context path. Admin routes
require an admin JWT. Public workshop listing and registration do not require
authentication. Workshop fees default to INR 1,499 when omitted.

### Public

- `GET /api/public/workshops` returns
  `data: { "workshopsEnabled": true, "paymentsEnabled": false, "items": [] }`.
  Items contain published workshops with `showOnLanding: true`; when workshops
  are disabled, `items` is empty.
- `POST /api/public/workshops/{id}/registrations` accepts
  `{"fullName":"...","email":"...","mobile":"..."}`. A free registration
  returns `data: { "registrationId": 123, "paymentRequired": false }`; a paid
  registration returns `data: { "registrationId": 123, "paymentRequired": true,
  "checkoutUrl": "https://..." }`. The amount is always read from the workshop
  record. Registration is rejected after its deadline or when capacity is full.
- `POST /api/public/workshops/payments/webhook` accepts Razorpay's raw webhook
  body and `X-Razorpay-Signature` header. Configure `RAZORPAY_WEBHOOK_SECRET`
  in backend secret storage; webhook signatures are verified before payment
  status is changed.

### Admin

- `GET /api/admin/workshops` and `GET /api/admin/workshops/{id}` list workshops.
- `POST /api/admin/workshops` creates a workshop; `GET/PUT/DELETE
  /api/admin/workshops/{id}` read, update, and delete one. Responses use
  `id`, `title`, `description`, `learningOutcomes` (string array),
  `durationDays`, `mode` (`ONLINE`, `OFFLINE`, or `HYBRID`), `startAt`, `endAt`,
  `registrationDeadline`, `venue`, `city`, `onlinePlatform`, `instructorName`,
  `language`, `targetAudience`, `prerequisites`, `feeAmount`, `capacity`,
  `coverImageUrl`, `status` (`DRAFT` or `PUBLISHED`), `showOnLanding`, and
  `registeredCount`.
- Create/update request bodies use those same fields. `feeAmount` defaults to
  INR 1,499, `status` defaults to `DRAFT`, and `showOnLanding` defaults to true.
- `PATCH /api/admin/workshops/{id}/publish` accepts `{"published":true}`.
- `DELETE /api/admin/workshops/{id}` deletes a workshop only if it has no
  registrations, preserving payment/registration history.
- `GET /api/admin/workshops/{id}/registrations` lists registrations and payment
  statuses.
- `GET /api/admin/config` returns boolean `workshopsEnabled` and
  `workshopPaymentsEnabled`. `PUT /api/admin/config` accepts
  `{"key":"workshopsEnabled","value":"false","category":"WORKSHOPS"}` or the
  corresponding `workshopPaymentsEnabled` key. Values may be JSON booleans or
  `"true"`/`"false"` strings.

Workshop payments use Razorpay Payment Links, created server-side. Set
`RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, and `RAZORPAY_WEBHOOK_SECRET` in the
backend deployment environment. Do not expose the key secret or webhook secret
to the frontend. Payments are disabled by default until the admin enables them.
