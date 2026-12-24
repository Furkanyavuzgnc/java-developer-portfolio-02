// 135-Provides.java
// Author: Furkan Yavuz Genç
// Description: The result of this method becomes a component. Useful for
// classes that cannot be annotated, such as those of the JDK.

package inject;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Provides {

    // Default: the name of the method
    String value() default "";
}
