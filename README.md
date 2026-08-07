# SnapLink - Production-Quality URL Shortener Service

SnapLink is a high-performance, production-ready URL shortener service backend built with **Java 21**, **Spring Boot 3**, and **MySQL**. It implements industry-best architectural practices including **Layered Architecture**, robust JWT stateless authentication, data access safety validation, comprehensive exception handling, and full containerization support.

---

## 🚀 Key Features

* **Secure Authentication**: Registered users receive a stateless **JWT (JSON Web Token)** that guards all profile and URL management CRUD operations. Passwords are securely hashed with **BCrypt**.
* **Base62 / Cryptographically Secure Random URL Shortening**: Generates collision-resistant 7-character short codes using a secure pseudo-random number generator (PRNG) with fallback duplicate recovery routines.
* **Custom Aliases**: Users can supply their own customizable shortcuts (e.g. `http://localhost:8080/my-custom-slug`) with automatic collision checks.
* **Redirection Engine**: Resolves custom aliases or short codes to original URLs using high-throughput HTTP 302 redirects.
* **Click-Through Tracking**: Collects analytical data by recording click counts on redirects.
* **Expiration Dates**: Allows users to optionally set a future expiration date, after which the URL automatically deactivates and redirects throw a `410 Gone` error.
* **Paginated Search**: Supports paginated list queries on original URLs, short codes, and custom aliases.
* **Unified API Design**: Ensures all controller responses consistently wrap payload data or errors within a standardized JSON Envelope schema.
* **OpenAPI Documentation**: Incorporates Swagger UI for interactive api-testing with built-in JWT security header authorization support.

---

## 🛠️ Tech Stack

* **Language**: Java 21
* **Framework**: Spring Boot 3.3.2
* **Build Automation**: Apache Maven
* **Database Access**: Spring Data JPA & Hibernate
* **Database**: MySQL 8.0.39
* **Security & Tokens**: Spring Security & JJWT (Java JWT) 0.12.5
* **Documentation**: Springdoc OpenAPI / Swagger UI 2.5.0
* **Testing Frameworks**: JUnit 5, Mockito
* **Containerization**: Docker & Docker Compose

---

## 📁 Package & Directory Structure

```text
src/
└── main/
    ├── java/
    │   └── com/
    │       └── snaplink/
    │           ├── config/          # SecurityConfig, OpenApiConfig
    │           ├── controller/      # RestControllers (Auth, User, URL CRUD, Redirection)
    │           ├── dto/             # Request/Response Data Transfer Objects & ApiResponse Envelope
    │           ├── entity/          # User & Url JPA Database Entities & Roles
    │           ├── exception/       # GlobalExceptionHandler & Custom Exceptions
    │           ├── mapper/          # User/Url Entity-to-DTO Mapper Components
    │           ├── repository/      # UserRepository & UrlRepository (JPA query interfaces)
    │           ├── security/        # CustomUserDetailsService & JwtFilter
    │           ├── service/         # Service Layer Interfaces (UserService, UrlService, etc.)
    │           │   └── impl/        # Service Implementations (AuthServiceImpl, etc.)
    │           └── util/            # Base62 & PRNG Code Generator
    └── resources/
        └── application.yml          # Core Spring Boot configurations
```

---

## 🔌 API Endpoints Summary

### Authentication
* `POST /auth/register` - Create user account and receive JWT access token.
* `POST /auth/login` - Authenticate using email and password to receive JWT.

### User Profile
* `GET /users/profile` - Fetch authenticated user details.
* `PUT /users/profile` - Modify profile name and email coordinates.

### URL Management (Protected)
* `POST /urls` - Generate a shortened URL (supports optional custom alias and expiration date parameters).
* `GET /urls` - Retrieve all URLs owned by authenticated user (supports `page`, `size`, `sortBy`, `sortDirection`, and `search` query query filters).
* `GET /urls/{id}` - Fetch single URL record metadata.
* `PUT /urls/{id}` - Edit shortened URL properties (Original URL, Custom Alias, Expiry, Active).
* `DELETE /urls/{id}` - Remove URL shortener record.

### Redirection (Public)
* `GET /{shortCode}` - Resolves code/alias, increments analytics, and redirects user to target address via HTTP 302.

---

## 🛠️ Local Development Setup

### Prerequisites
* Java 21 JDK installed and configured on your `PATH`.
* Apache Maven installed.
* Local running instance of MySQL server (default database named `snaplink`).

### Configuration
Update the database coordinates in `src/main/resources/application.yml` or supply environment variables:
```bash
export SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/snaplink?createDatabaseIfNotExist=true
export SPRING_DATASOURCE_USERNAME=your_username
export SPRING_DATASOURCE_PASSWORD=your_password
```

### Running Locally
1. Build the application:
   ```bash
   mvn clean package
   ```
2. Run the application:
   ```bash
   mvn spring-boot:run
   ```
   The backend service starts at `http://localhost:8080`.
3. Open Swagger UI to test API endpoints:
   ```text
   http://localhost:8080/swagger-ui/index.html
   ```

---

## 🐳 Docker Deployment

The application features complete multi-container orchestration.

1. Build and boot containers:
   ```bash
   docker-compose up --build -d
   ```
   This automatically builds the spring boot container using a multi-stage `Dockerfile` and boots it along with a MySQL 8 container.
2. Verify container logs:
   ```bash
   docker-compose logs -f app
   ```
3. Stop and tear down container services:
   ```bash
   docker-compose down -v
   ```

---

## 🖥️ React Frontend Setup (SnapLink Client)

The React client dashboard is located in the `frontend/` directory. It communicates with the Spring Boot backend at `http://localhost:8080` using a configured Axios interceptor.

### Features
* **Stateless Auth Flow**: Keeps sessions active using secure local storage values synchronized through React context.
* **Premium Dashboard Design**: A dark-theme responsive design featuring ocean colors, glassmorphism card controls, smooth transitions, and hover-triggered micro-animations.
* **CRUD Management**: Create, edit, list, and delete short URLs, with full paginated search capabilities.
* **Inline Profile Customizer**: Update personal account information directly from the user settings layout.

### Running Frontend Locally
1. Navigate to the frontend directory:
   ```bash
   cd frontend
   ```
2. Install dependencies:
   ```bash
   npm install
   ```
3. Start the Vite development server:
   ```bash
   npm run dev
   ```
   The user interface is served at `http://localhost:5173/`.

---

## 🧪 Testing

We utilize JUnit 5 and Mockito to perform isolated Unit Testing on Services.
To run the automated tests:
```bash
mvn test
```

---

## 🔮 Future Enhancements
* **Redis Cache**: Store URL mappings in-memory to resolve redirects with sub-millisecond latencies.
* **Rate Limiting**: Integrate Spring Cloud Gateway or Bucket4j to prevent brute-force API scraping.
* **Geographical Analytics**: Collect and plot client statistics (e.g., country, device, browser agent) on a interactive chart canvas.

