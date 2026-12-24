# 120 – File Storage API with Spring Boot

Upload, download and version files over HTTP.

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `FileStorageApplication`.

Or from a terminal with Maven:

```
mvn spring-boot:run
```

The files and the database are stored in the folder `storage` of the project.

## Endpoints

| Method | Path | Description |
|---|---|---|
| POST | `/api/files` | Uploads a file (form field `file`) |
| GET | `/api/files` | Lists all files |
| GET | `/api/files/{name}` | Downloads the newest version, or another one with `?version=2` |
| GET | `/api/files/{name}/versions` | Lists the versions |
| POST | `/api/files/{name}/versions/{version}/restore` | Makes an old version the newest one |
| DELETE | `/api/files/{name}` | Deletes the file with all versions |

```
curl -F "file=@notes.txt" http://localhost:8080/api/files
curl -O http://localhost:8080/api/files/notes.txt
```

Run the tests with `mvn test`.

## Security

- User input is never used as a path: files are stored under the SHA-256 value of their content
- Downloads are always sent as attachments, so uploaded pages cannot run scripts
- The size of uploads is limited
- There is no login. The server therefore only listens on `localhost`

## What I Learned

- Multipart uploads and streaming large files
- Content-addressed storage: equal files need space only once
- Keeping database and disk consistent
- Partial downloads and caching with `ETag`
