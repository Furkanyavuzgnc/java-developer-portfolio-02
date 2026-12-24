// 128-Disabled.java
// Author: Furkan Yavuz Genç
// Description: Skips a test. The reason must be given, so nobody forgets
// why.

package minitest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Disabled {

    String value();
}
