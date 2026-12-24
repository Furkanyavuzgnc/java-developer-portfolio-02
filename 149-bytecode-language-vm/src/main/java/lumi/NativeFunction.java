// 149-NativeFunction.java
// Author: Furkan Yavuz Genç
// Description: A function that is written in Java.

package lumi;

import java.util.List;

// parameters: -1 means any number
record NativeFunction(String name, int parameters, Body body) {

    @FunctionalInterface
    interface Body {
        // Errors are reported with an IllegalArgumentException.
        Object call(List<Object> arguments);
    }
}
