// 135-Component.java
// Author: Furkan Yavuz Genç
// Description: The container creates one object of this class and shares it.

package inject;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Component {

    // Default: the name of the class with a small first letter
    String value() default "";
}
