# ZeRo – Virtual Try-On Backend

A Kotlin-based backend for **ZeRo**, a virtual clothing try-on application. This repository contains the backend API built with Ktor and provides user authentication, digital model photo management, and product retrieval.

> **Repository scope:** This repository contains the backend service, not the Android application.

## Overview

The backend is responsible for:
- Registering users and authenticating login requests
- Issuing and validating JSON Web Tokens (JWT)
- Returning the authenticated user's profile
- Accepting a user's digital model photo and storing it in Supabase Storage
- Saving and retrieving digital model records
- Returning product lists and individual product details

## Technology Stack

| Area | Technologies |
|---|---|
| Language | Kotlin |
| Backend framework | Ktor 3 |
| Runtime | JVM 21, Netty |
| Database | PostgreSQL |
| Database access | JetBrains Exposed, JDBC |
| Connection pooling | HikariCP |
| Authentication | JWT |
| Password hashing | jBCrypt |
| File storage | Supabase Storage |
| Serialization | kotlinx.serialization |
| Build tool | Gradle Kotlin DSL |

## Architecture

The codebase separates HTTP routing, service logic, repository operations, and database table definitions.

```text
Client (Android application)
          |
          | HTTP / JSON
          v
     Ktor API (Netty)
          |
          +------ Routes
          |          |
          |          v
          |       Services
          |          |
          |          v
          |      Repositories
          |          |
          |          v
          |       Exposed ORM
          |          |
          |          v
          |       PostgreSQL
          |
          +------ Supabase Storage
          |
          +------ JWT authentication
```

## Main API Endpoints

The configured API runs on port `8080` by default.

| Method | Endpoint | Description | Authentication |
|---|---|---|---|
| POST | `/api/users/register` | Register a user | Not required |
| POST | `/api/users/login` | Authenticate a user and receive a JWT | Not required |
| GET | `/api/users/me` | Retrieve the authenticated user's profile | Required |
| POST | `/api/digital-model/photos` | Upload a digital model photo | Required |
| GET | `/api/digital-model` | Retrieve the authenticated user's saved digital model | Required |
| GET | `/api/products` | Retrieve all products | Not required |
| GET | `/api/products/{id}` | Retrieve a product by ID | Not required |

For protected endpoints, send the token in the request header:

```http
Authorization: Bearer <your_jwt_token>
```

### Digital model photo upload

The photo upload endpoint accepts `multipart/form-data` with the file field name:

```text
modelPhoto
```

The current implementation validates the uploaded image and accepts JPEG, PNG, or WebP files up to 10 MB in the Supabase storage service. The uploaded image is stored in the `digital-model-photos` bucket, and the associated record is saved in PostgreSQL.

## Project Structure

```text
VirtualTryOn-Backend/
├── gradle/
├── src/
│   ├── main/
│   │   ├── kotlin/
│   │   │   ├── data/
│   │   │   │   ├── dto/
│   │   │   │   ├── repository/
│   │   │   │   └── tables/
│   │   │   ├── routes/
│   │   │   ├── service/
│   │   │   ├── DatabaseFactory.kt
│   │   │   ├── JwtConfig.kt
│   │   │   ├── Routing.kt
│   │   │   ├── Security.kt
│   │   │   ├── Serialization.kt
│   │   │   └── main.kt
│   │   └── resources/
│   │       └── application.yaml
│   └── test/
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── settings.gradle.kts
```

## Getting Started

### Prerequisites

- JDK 21
- Git
- Access to the configured PostgreSQL database
- A Supabase project with a Storage bucket named `digital-model-photos`

### 1. Clone the repository

```bash
git clone https://github.com/sewmijayamali-star/VirtualTryOn-Backend.git
cd VirtualTryOn-Backend
```

### 2. Configure environment variables

Set the following environment variables before starting the application:

| Variable | Purpose |
|---|---|
| `DB_PASSWORD` | Password for the PostgreSQL connection |
| `JWT_SECRET` | Secret used to sign and validate JWTs |
| `SUPABASE_URL` | Supabase project URL |
| `SUPABASE_SERVICE_ROLE_KEY` | Supabase service-role key used by the backend for Storage operations |
| `FASHN_API_KEY` | API key required by the FASHN service client, if that service is used |

Keep secret values out of source control. Do not commit `.env` files, database passwords, JWT secrets, or Supabase service-role keys.

**Database configuration note:** The current `DatabaseFactory.kt` contains the PostgreSQL host and username in the source code and reads the password from `DB_PASSWORD`. Update that configuration for your own database environment before running the project elsewhere.

### 3. Run the backend

On Windows:

```powershell
.\gradlew.bat run
```

On macOS or Linux:

```bash
./gradlew run
```

The Ktor application is configured to listen on:

```text
http://localhost:8080
```

## Authentication Flow

1. A client sends user details to `/api/users/register`.
2. The backend hashes the password before saving the user record.
3. The client sends login credentials to `/api/users/login`.
4. The backend verifies the password and returns a JWT.
5. The client includes the JWT as a Bearer token when calling protected endpoints.
6. Ktor validates the token before allowing access to protected routes.

## External Services

- **Supabase Storage:** Stores uploaded digital model photos. The backend uses the `digital-model-photos` bucket and generates signed URLs for private images.
- **FASHN API client:** The repository includes a service class for sending try-on requests and checking prediction status. The current Ktor routing configuration does not expose a try-on endpoint yet.

## API Testing

API endpoints can be tested with Postman. For protected routes, first obtain a JWT from the login endpoint and then include it as a Bearer token in the request's Authorization header.

## Notes

- This repository is the backend component of the ZeRo virtual try-on application.
- Product retrieval and digital model management are implemented as separate API route groups.
- Configure your own database and service credentials before running the backend.
- Do not assume a FASHN try-on workflow is available through the HTTP API until its service has been connected to a route.

## Author

**Sewmini Samarasinghe**

- GitHub: [@sewmijayamali-star](https://github.com/sewmijayamali-star)
- Project repository: [VirtualTryOn-Backend](https://github.com/sewmijayamali-star/VirtualTryOn-Backend)
