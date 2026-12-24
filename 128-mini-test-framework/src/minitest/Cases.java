// 128-Cases.java
// Author: Furkan Yavuz Genç
// Description: Runs a test several times. Each text contains the arguments,
// separated by commas.

package minitest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Cases {

    String[] value();
}
