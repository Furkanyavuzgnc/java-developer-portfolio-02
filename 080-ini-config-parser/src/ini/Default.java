// 080-Default.java
// Author: Furkan Yavuz Genç
// Description: Marks a value that may be missing in the file and defines its
// replacement.

package ini;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// RUNTIME is necessary, otherwise reflection cannot see the annotation.
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.RECORD_COMPONENT)
public @interface Default {

    String value();
}
