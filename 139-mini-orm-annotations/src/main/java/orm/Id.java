// 139-Id.java
// Author: Furkan Yavuz Genç
// Description: The primary key. It must be a Long and is created by the
// database.

package orm;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Id {
}
