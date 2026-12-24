// 118-Subscribe.java
// Author: Furkan Yavuz Genç
// Description: Marks a method that wants to receive events. The type of its
// parameter decides which ones.

package bus;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Without RUNTIME, the annotation would not be visible for reflection.
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Subscribe {

    // Larger numbers are called first.
    int priority() default 0;

    // Asynchronous methods run in another thread. The publisher does not wait.
    boolean async() default false;
}
