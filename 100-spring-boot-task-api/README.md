# 100 – Spring Boot Task API

A REST API for managing tasks with validation, filters, pages and clear error messages.

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `TaskApiApplication`.

Or from a terminal with Maven:

```
mvn spring-boot:run
```

The API is then available at `http://localhost:8080/api/tasks`. The data is stored in an in-memory
H2 database and is lost when the application stops.

## Endpoints

| Method | Path | Description |
|---|---|---|
| POST | `/api/tasks` | Create a task |
| GET | `/api/tasks?status=OPEN&text=milk&page=0&size=20` | Search |
| GET | `/api/tasks/{id}` | Read one task |
| PUT | `/api/tasks/{id}` | Change a task |
| PATCH | `/api/tasks/{id}/status` | Change only the status |
| DELETE | `/api/tasks/{id}` | Delete a task |

## Example

```
curl -X POST http://localhost:8080/api/tasks -H "Content-Type: application/json" -d "{\"title\": \"Buy milk\"}"
```

An invalid request returns the names of the wrong fields:

```json
{
  "status": 400,
  "detail": "The request contains invalid fields.",
  "fields": { "title": "must not be blank" }
}
```

Run the tests with `mvn test`.

## What I Learned

- Layers of a Spring Boot application: controller, service and repository
- Separating entities from the JSON of the API
- Bean Validation and error handling in one place
- Paging and optional filters with Spring Data JPA
- Testing the API with MockMvc
