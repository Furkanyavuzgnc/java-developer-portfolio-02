# 130 – Spring Boot JWT Notes API

A REST API for personal notes. Users register, log in and only see their own notes.

## Features

- Registration and login with BCrypt password hashes
- Short-lived access tokens (JWT) and refresh tokens that work only once
- If a used refresh token appears again, all sessions of the user end
- Create, change, delete and search notes
- Tests with a focus on security, for example manipulated tokens

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `NotesApplication`.

Or from a terminal with Maven:

```
mvn spring-boot:run
```

The API is available at `http://localhost:8080`. Run the tests with `mvn test`.

## The Secret Key

The key that signs the tokens is not part of the project. Set the environment variable `JWT_SECRET` with at
least 32 random characters. Without it, a random key is created and all access tokens become invalid after a
restart.

## Addresses

| Method | Path | Body |
|---|---|---|
| POST | `/api/auth/register` | `name`, `password` (at least 10 characters) |
| POST | `/api/auth/login` | `name`, `password` |
| POST | `/api/auth/refresh` | `refreshToken` |
| POST | `/api/auth/logout` | `refreshToken` |
| GET | `/api/notes?search=&page=` | |
| POST | `/api/notes` | `title`, `text` |
| GET, PUT, DELETE | `/api/notes/{id}` | PUT: `title`, `text` |

All addresses below `/api/notes` need the header `Authorization: Bearer <accessToken>`.

## Limits

Logging out revokes the refresh token, but an access token stays valid until it expires (10 minutes). There is
no limit for the number of login attempts, and a public server would also need HTTPS.

## What I Learned

- Spring Security as a resource server with JWT
- The difference between access tokens and refresh tokens
- Answering 404 instead of 403, so nobody learns which notes exist
- Restricting a repository to methods that always need the owner
