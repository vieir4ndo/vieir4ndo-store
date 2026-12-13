# 🛒 Vieir4ndo Store
E-commerce REST API built with **Java 21** and **Spring Boot**, inspired by the Marene Store API, developed as a portfolio project following industry standards: layered architecture, **JWT** authentication, **JPA/Hibernate** persistence on top of **SQLite**, **OpenAPI/Swagger** documentation, and global exception handling.
---
## ✨ Tech Stack
| Category          | Technology                               |
|--------------------|-------------------------------------------|
| Language           | Java 21                                   |
| Framework          | Spring Boot 4                             |
| Security           | Spring Security + JWT (jjwt)              |
| Persistence        | Spring Data JPA + Hibernate                |
| Database           | SQLite                                    |
| Documentation      | springdoc-openapi (Swagger UI)            |
| Validation         | Jakarta Bean Validation                   |
| Boilerplate        | Lombok                                    |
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
│   ├── controller/ 
│   ├── dto/ 
│   ├── domain/ 
│   ├── repository/ 
│   ├── service/
├── catalog/        # Products, categories and stock
│   ├── controller/ 
│   ├── dto/ 
│   ├── domain/ 
│   ├── repository/ 
│   ├── service/
├── order/          # Orders (Command pattern + domain events)
│   ├── controller/ 
│   ├── dto/ 
│   ├── domain/ 
│   ├── command/ 
│   ├── event/ 
│   ├── repository/ 
│   ├── service/
├── security/       # JwtService, JwtAuthenticationFilter, UserDetailsService
└── common/         # Config (Security/OpenAPI), global exceptions, base domain
```
### Patterns applied
- **Layered Architecture**: Controller → Service → Repository → Domain.
- **DTO Pattern**: requests/responses decoupled from JPA entities.
- **Command Pattern**: order creation via `CreateOrderCommand` + `CreateOrderHandler`, with an atomic transaction (stock validation, stock deduction and persistence).
- **Domain Events**: `OrderCreatedEvent` published through `ApplicationEventPublisher` after order creation (decoupling side effects, e.g. future notifications).
- **Global Exception Handling**: `@RestControllerAdvice` with domain exceptions (`ResourceNotFoundException`, `BusinessException`).
- **Stateless JWT Auth**: custom filter (`JwtAuthenticationFilter`) + `SecurityUser` (`UserDetails`) integrated with Spring Security.
- **Role-based Authorization**: `@PreAuthorize("hasRole('ADMIN')")` on administrative endpoints.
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
## 📚 Main Endpoints
### Auth (`/api/v1/auth`)
| Method | Route       | Description                  | Access  |
|--------|-------------|--------------------------------|---------|
| POST   | `/register` | Creates a new user              | Public  |
| POST   | `/login`    | Authenticates and issues JWT    | Public  |
### Users (`/api/v1/users`)
| Method | Route   | Description                        | Access        |
|--------|---------|----------------------------------------|---------------|
| GET    | `/me`   | Current authenticated user's data       | Authenticated |
| GET    | `/{id}` | Finds user by ID                        | Authenticated |
### Categories (`/api/v1/categories`)
| Method | Route   | Description           | Access |
|--------|---------|---------------------------|--------|
| GET    | `/`     | Lists categories           | Public |
| GET    | `/{id}` | Finds by ID                | Public |
| POST   | `/`     | Creates a category         | ADMIN  |
| PUT    | `/{id}` | Updates a category         | ADMIN  |
| DELETE | `/{id}` | Removes a category         | ADMIN  |
### Products (`/api/v1/products`)
| Method | Route          | Description                             | Access |
|--------|----------------|----------------------------------------------|--------|
| GET    | `/`            | Paginated search (name, category)             | Public |
| GET    | `/{id}`        | Finds by ID                                    | Public |
| POST   | `/`            | Creates a product                              | ADMIN  |
| PUT    | `/{id}`        | Updates a product                              | ADMIN  |
| PATCH  | `/{id}/stock`  | Adjusts stock                                  | ADMIN  |
| DELETE | `/{id}`        | Deactivates a product (soft delete)            | ADMIN  |
### Orders (`/api/v1/orders`)
| Method | Route   | Description                                       | Access        |
|--------|---------|--------------------------------------------------------|---------------|
| POST   | `/`     | Creates an order (validates/deducts stock)              | Authenticated |
| GET    | `/`     | Lists the authenticated user's orders (paginated)       | Authenticated |
| GET    | `/{id}` | Finds order by ID                                       | Authenticated |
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
### Running tests
```bash
./mvnw test
```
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
- [ ] Order cancellation with stock restocking
- [ ] CI/CD (GitHub Actions)
---
## 📄 License
Project built for portfolio/learning purposes.
