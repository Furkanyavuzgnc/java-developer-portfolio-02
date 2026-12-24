// 135-Prototype.java
// Author: Furkan Yavuz Genç
// Description: A new object is created each time when this component is
// needed.

package inject;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Prototype {
}
