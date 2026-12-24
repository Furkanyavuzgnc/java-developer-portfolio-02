// 126-ImageFilter.java
// Author: Furkan Yavuz Genç
// Description: A filter creates a new image and never changes the original
// one.

package filter;

import java.util.concurrent.ForkJoinPool;

public interface ImageFilter {

    String name();

    Pixels apply(Pixels source, ForkJoinPool pool);
}
