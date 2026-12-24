// 121-Funnel.java
// Author: Furkan Yavuz Genç
// Description: Turns an object into bytes, so that the filter can calculate
// a hash.

package bloom;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

// The method hashCode() has only 32 bits and is often of low quality.
@FunctionalInterface
public interface Funnel<T> {

    byte[] toBytes(T value);

    static Funnel<String> strings() {
        return text -> text.getBytes(StandardCharsets.UTF_8);
    }

    static Funnel<Long> longs() {
        return number -> ByteBuffer.allocate(Long.BYTES).putLong(number).array();
    }
}
