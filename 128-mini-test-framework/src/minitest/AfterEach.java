// 128-AfterEach.java
// Author: Furkan Yavuz Genç
// Description: Marks a method that runs after every test, also after a
// failure.

package minitest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface AfterEach {
}
