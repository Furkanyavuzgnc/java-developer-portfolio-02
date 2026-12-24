// 112-Provider.java
// Author: Furkan Yavuz Genç
// Description: A company that is asked for offers. A real one would call a
// web service here.

package trip;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface Provider {

    String name();

    // Must return immediately. The offers arrive later through the future.
    CompletableFuture<List<Offer>> search(TripRequest request);
}
