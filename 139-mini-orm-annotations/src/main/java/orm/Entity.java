// 139-Entity.java
// Author: Furkan Yavuz Genç
// Description: Objects of this class are stored in a table.

package orm;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Entity {

    // Default: the name of the class, for example BookLoan -> book_loan
    String table() default "";
}
