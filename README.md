# 🛒 Vieir4ndo Store

E-commerce REST API built with **Java 21** and **Spring Boot**, inspired by the Marene Store API, developed as a portfolio project following industry standards: layered architecture, **JWT** authentication, **JPA/Hibernate** persistence on top of **SQLite**, **OpenAPI/Swagger** documentation, event-driven notifications, automated tests with coverage reporting, and a CI/CD pipeline with SonarCloud analysis.

---

## ✨ Tech Stack

| Category           | Technology                                 |
|--------------------|--------------------------------------------|
| Language           | Java 21                                    |
| Framework          | Spring Boot 4                              |
| Security           | Spring Security + JWT (jjwt)               |
| Persistence        | Spring Data JPA + Hibernate                |
| Database           | SQLite                                     |
| Documentation      | springdoc-openapi (Swagger UI)             |
| Validation         | Jakarta Bean Validation                    |
| Boilerplate        | Lombok                                     |
| Testing            | JUnit 5, Mockito, AssertJ                  |
| Coverage           | JaCoCo                                     |
| Code Quality       | SonarCloud                                 |
| CI/CD              | GitHub Actions                             |
| Build              | Maven                                      |

---

## 🏗️ Architecture

The project is organized by **domain modules** (feature-based), each with its own layers:

```
com.vieir4ndo.vieir4ndostore
├── auth/           # Registration, login and JWT token issuing
│   ├── controller/
│   ├── dto/
│   └── service/
├── user/           # User data
│   ├── controller/ dto/ domain/ repository/ service/
├── catalog/        # Products, categories and stock
│   ├── controller/ dto/ domain/ repository/ service/
├── order/          # Orders (Command pattern + domain events)
│   ├── controller/ dto/ domain/ command/ event/ repository/ service/
├── notification/   # In-app notifications, reacting to domain events
│   ├── controller/ dto/ domain/ repository/ service/
├── security/       # JwtService, JwtAuthenticationFilter, UserDetailsService
└── common/         # Config (Security/OpenAPI), global exceptions, base domain
```

### Patterns applied
- **Layered Architecture**: Controller → Service → Repository → Domain.
- **DTO Pattern**: requests/responses decoupled from JPA entities.
- **Command Pattern**: order creation (`CreateOrderCommand` + `CreateOrderHandler`) and status transitions (`UpdateOrderStatusCommand` + `UpdateOrderStatusHandler`) run as atomic transactions with explicit business validation.
- **State Machine**: order lifecycle (`PENDING → PAID → SHIPPED → DELIVERED`, with `CANCELLED` as an escape hatch) enforced by `OrderStatus#canTransitionTo`, including automatic stock restocking on cancellation.
- **Domain Events + Observer Pattern**: `OrderCreatedEvent` and `OrderStatusChangedEvent` are published through `ApplicationEventPublisher` and consumed asynchronously (`@Async @EventListener`) by independent listeners — fully decoupling the order module from side effects such as notifications, logging, or future integrations (email, payment gateway, logistics).
- **Event-Driven Notifications**: order listeners call `NotificationService` to persist an in-app `Notification` per event, which the user can list/count/mark as read through the `notification` module — without the order module knowing anything about notifications' internals.
- **Global Exception Handling**: `@RestControllerAdvice` with domain exceptions (`ResourceNotFoundException`, `BusinessException`).
- **Stateless JWT Auth**: custom filter (`JwtAuthenticationFilter`) + `SecurityUser` (`UserDetails`) integrated with Spring Security.
- **Role-based Authorization**: `@PreAuthorize("hasRole('ADMIN')")` on administrative endpoints, plus contextual ownership checks (e.g. a customer can cancel their own order but not perform an admin-only transition).

---

## 🔐 Authentication

The API uses **JWT Bearer Token**. Flow:

1. `POST /api/v1/auth/register` — creates a new user.
2. `POST /api/v1/auth/login` — returns an `accessToken`.
3. Send the token on protected requests:
   ```
   Authorization: Bearer <token>
   ```

---

## 🔔 Events & Notifications

The API follows an **event-driven** approach to decouple core business logic from side effects:

1. A state-changing operation (order creation, order status transition) completes its transaction and publishes a **domain event** through Spring's `ApplicationEventPublisher`:
   - `OrderCreatedEvent`
   - `OrderStatusChangedEvent` (fired for every valid transition: `PAID`, `SHIPPED`, `DELIVERED`, `CANCELLED`)
2. One or more `@EventListener` components consume the event **asynchronously** (`@Async`, backed by `@EnableAsync`), without blocking the original request/transaction:
   - `OrderCreatedListener` / `OrderStatusChangedListener` log the event and delegate to `NotificationService`.
3. `NotificationService` persists an in-app `Notification` entity for the affected user, exposed through the `notification` module endpoints (list, unread count, mark as read).

This design means new reactions to an event (sending an e-mail, calling a payment gateway, pushing a WebSocket message) can be added as **new listeners**, with zero changes to the order module itself — a direct application of the Open/Closed Principle.

```
Order Service / Handler --publish--> ApplicationEventPublisher
                                              |
                 -------------------------------------------------
                 |                                               |
   OrderCreatedListener /                                (future listeners:
   OrderStatusChangedListener                         email, push, webhook...)
                 |
                 v
     NotificationService.notify(...)
                 |
                 v
   Notification persisted (per user)
```

---

## 📚 Main Endpoints

### Auth (`/api/v1/auth`)

| Method | Route       | Description                    | Access  |
|--------|-------------|--------------------------------|---------|
| POST   | `/register` | Creates a new user             | Public  |
| POST   | `/login`    | Authenticates and issues JWT   | Public  |

### Users (`/api/v1/users`)

| Method | Route   | Description                          | Access        |
|--------|---------|--------------------------------------|---------------|
| GET    | `/me`   | Current authenticated user's data    | Authenticated |
| GET    | `/{id}` | Finds user by ID                     | Authenticated |

### Categories (`/api/v1/categories`)

| Method | Route   | Description                | Access |
|--------|---------|----------------------------|--------|
| GET    | `/`     | Lists categories           | Public |
| GET    | `/{id}` | Finds by ID                | Public |
| POST   | `/`     | Creates a category         | ADMIN  |
| PUT    | `/{id}` | Updates a category         | ADMIN  |
| DELETE | `/{id}` | Removes a category         | ADMIN  |

### Products (`/api/v1/products`)

| Method | Route          | Description                                  | Access |
|--------|----------------|----------------------------------------------|--------|
| GET    | `/`            | Paginated search (name, category)            | Public |
| GET    | `/{id}`        | Finds by ID                                  | Public |
| POST   | `/`            | Creates a product                            | ADMIN  |
| PUT    | `/{id}`        | Updates a product                            | ADMIN  |
| PATCH  | `/{id}/stock`  | Adjusts stock                                | ADMIN  |
| DELETE | `/{id}`        | Deactivates a product (soft delete)          | ADMIN  |

### Orders (`/api/v1/orders`)

| Method | Route          | Description                                        | Access        |
|--------|----------------|----------------------------------------------------|---------------|
| POST   | `/`            | Creates an order (validates/deducts stock)         | Authenticated |
| GET    | `/`            | Lists the authenticated user's orders (paginated)  | Authenticated |
| GET    | `/{id}`        | Finds order by ID                                  | Authenticated |
| PATCH  | `/{id}/status` | Transitions order status (see state machine)       | Authenticated*|

\* `PATCH /{id}/status`: admins can perform any valid transition; regular users may only cancel (`CANCELLED`) their own orders.

### Notifications (`/api/v1/notifications`)

| Method | Route            | Description                            | Access        |
|--------|------------------|----------------------------------------|---------------|
| GET    | `/`              | Lists the authenticated user's notifications (paginated)| Authenticated |
| GET    | `/unread-count`  | Returns the count of unread notifications| Authenticated |
| PATCH  | `/{id}/read`     | Marks a single notification as read    | Authenticated |
| PATCH  | `/read-all`      | Marks all notifications as read        | Authenticated |

> 📖 Full interactive documentation available via Swagger UI (see below).

---

## 🚀 Getting Started

### Prerequisites
- Java 21+
- Maven (or use the included wrapper `./mvnw`)

### Running locally

```bash
# clone the repository
git clone https://github.com/<your-username>/vieir4ndo-store.git
cd vieir4ndo-store

# run
./mvnw spring-boot:run
```

The application starts on `http://localhost:8080`.

The **SQLite** database is created automatically at `~/vieir4ndo-store.db` (via `spring.jpa.hibernate.ddl-auto=update`), requiring no additional setup.

### API Documentation (Swagger)

Once the application is running, visit:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

---

## 🧪 Testing & Coverage

The project has an extensive **unit test suite** (70+ tests) covering services, command handlers, security components and domain logic, using **JUnit 5**, **Mockito** and **AssertJ**:

- `AuthServiceTest`, `UserServiceTest`, `CategoryServiceTest`, `CatalogServiceTest`, `NotificationServiceTest` — service-layer business rules, validation and exception paths.
- `CreateOrderHandlerTest`, `UpdateOrderStatusHandlerTest`, `OrderStatusTest` — order creation, the status state machine, stock deduction/restocking and authorization rules.
- `JwtServiceTest`, `SecurityUserTest`, `CustomUserDetailsServiceTest` — token generation/validation and Spring Security integration.

Run the full suite:

```bash
./mvnw test
```

Generate a local HTML coverage report with **JaCoCo** (bound to the `test` phase):

```bash
./mvnw clean verify
open target/site/jacoco/index.html
```

---

## 🔄 CI/CD

Every push and pull request to `main` triggers a [GitHub Actions](.github/workflows/ci.yml) pipeline that:

1. Checks out the repository with full history (required for SonarCloud blame/new-code analysis).
2. Sets up **JDK 21** (Temurin) with Maven dependency caching.
3. Runs `./mvnw clean verify` — compiling, running the full test suite and generating the **JaCoCo** coverage report.
4. Runs the **SonarCloud** scanner (`sonar-maven-plugin`), uploading test results and coverage data for static analysis, code smells, security hotspots and quality gate evaluation.
5. Publishes the Surefire test reports and JaCoCo coverage report as build artifacts.

### Setting up SonarCloud

To enable analysis on your own fork/repository:

1. Create a project on [SonarCloud](https://sonarcloud.io) linked to your GitHub repository.
2. Update `sonar.organization` and `sonar.projectKey` in `pom.xml` to match your SonarCloud organization and project key.
3. Generate a SonarCloud token and add it as a repository secret named `SONAR_TOKEN` (Settings → Secrets and variables → Actions).
4. Push to `main` (or open a pull request) — the workflow will build, test and publish the analysis automatically.

---

## ⚙️ Configuration

Main properties in `src/main/resources/application.properties`:

```properties
# Datasource SQLite
spring.datasource.url=jdbc:sqlite:${user.home}/vieir4ndo-store.db

# JWT
app.jwt.secret=<base64-secret>
app.jwt.expiration-ms=3600000
app.jwt.refresh-expiration-ms=86400000
```

> ⚠️ In production, replace `app.jwt.secret` with an environment variable and use a strong, unique secret.

---

## 🗺️ Roadmap

- [ ] Refresh token endpoint
- [ ] Advanced order pagination/filtering (status, date)
- [ ] Integration tests with Testcontainers
- [ ] Controller-level tests (`@WebMvcTest`) for request validation and security rules
- [ ] Real-time notifications via WebSocket/SSE
- [ ] E-mail notification channel (on top of in-app notifications)

---

## 📄 License

Project built for portfolio/learning purposes.
