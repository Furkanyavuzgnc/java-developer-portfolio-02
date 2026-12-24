# 106 – URL Shortener with Spring Boot

Creates short links, redirects visitors and counts the clicks.

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `UrlShortenerApplication`.

Or from a terminal with Maven:

```
mvn spring-boot:run
```

Open `http://localhost:8080` for a small web page, or use the API. The data is stored in an in-memory
database and is lost when the application stops.

## Endpoints

| Method | Path | Description |
|---|---|---|
| POST | `/api/links` | `{"url": "...", "alias": "my-link", "validDays": 30}` (alias and days are optional) |
| GET | `/{code}` | Redirects to the original address |
| GET | `/api/links/{code}` | Shows the link and its clicks |
| DELETE | `/api/links/{code}` | Deletes the link |

Run the tests with `mvn test`.

## Notes

- Only `http` and `https` addresses are accepted
- Codes are random, so links cannot be guessed by counting
- There are no user accounts: everybody who can reach the service can delete links.
  Therefore it only listens on `localhost`.

## What I Learned

- HTTP redirects and the difference between 301 and 302
- Caching with `@Cacheable` and removing outdated entries
- Counting clicks correctly with many simultaneous visitors
- Handling duplicate keys with the database instead of checking first
