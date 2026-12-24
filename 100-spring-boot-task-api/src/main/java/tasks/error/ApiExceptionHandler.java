// 100-ApiExceptionHandler.java
// Author: Furkan Yavuz Genç
// Description: Converts exceptions to JSON in the standard "problem details"
// format (RFC 9457).

package tasks.error;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tasks.task.InvalidStatusChangeException;
import tasks.task.TaskNotFoundException;

import java.util.Map;
import java.util.TreeMap;

// The parent class already handles the usual errors of Spring, for example
// broken JSON or a wrong HTTP method.
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(TaskNotFoundException.class)
    public ProblemDetail handleNotFound(TaskNotFoundException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
    }

    @ExceptionHandler(InvalidStatusChangeException.class)
    public ProblemDetail handleStatusChange(InvalidStatusChangeException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, error.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleConflict(OptimisticLockingFailureException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "The task was changed by somebody else. Please load it again.");
    }

    // Tell the client which fields are wrong, not only that something is wrong.
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException error,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {

        Map<String, String> fields = new TreeMap<>();
        error.getBindingResult().getFieldErrors().forEach(field ->
                fields.put(field.getField(), String.valueOf(field.getDefaultMessage())));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "The request contains invalid fields.");
        problem.setProperty("fields", fields);
        return ResponseEntity.badRequest().body(problem);
    }
}
