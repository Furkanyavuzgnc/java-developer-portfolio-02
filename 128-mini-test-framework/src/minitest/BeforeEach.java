// 128-BeforeEach.java
// Author: Furkan Yavuz Genç
// Description: Marks a method that runs before every test, for example to
// create test data.

package minitest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface BeforeEach {
}
