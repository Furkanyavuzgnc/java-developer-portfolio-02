// 088-ValidationError.java
// Author: Furkan Yavuz Genç
// Description: A problem with one field. Paths such as "address.city"
// describe nested fields.

package validation;

public record ValidationError(String field, String message) {

    public ValidationError inside(String parent) {
        return new ValidationError(field.isEmpty() ? parent : parent + "." + field, message);
    }

    @Override
    public String toString() {
        return field + ": " + message;
    }
}
