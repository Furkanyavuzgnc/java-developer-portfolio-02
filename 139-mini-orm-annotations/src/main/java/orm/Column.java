// 139-Column.java
// Author: Furkan Yavuz Genç
// Description: Settings of a column. Fields without this annotation are
// stored too.

package orm;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Column {

    String name() default "";

    boolean required() default false;

    boolean unique() default false;
}
