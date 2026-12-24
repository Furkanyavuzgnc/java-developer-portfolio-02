// 128-Test.java
// Author: Furkan Yavuz Genç
// Description: Marks a method as a test.

package minitest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Test {

    // A readable name. The name of the method is used if it is empty.
    String value() default "";

    // The test must throw this exception. None means: no exception expected.
    Class<? extends Throwable> expected() default None.class;

    // 0 means: no limit
    long timeoutMillis() default 0;

    // Annotations cannot contain null, so a special class is needed.
    final class None extends Throwable {
        private None() {
        }
    }
}
