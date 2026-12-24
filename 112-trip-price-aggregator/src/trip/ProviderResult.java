// 112-ProviderResult.java
// Author: Furkan Yavuz Genç
// Description: What happened with one provider. A failure is a normal result
// and does not stop the others.

package trip;

import java.util.List;

public sealed interface ProviderResult {

    String provider();

    long millis();

    record Success(String provider, long millis, List<Offer> offers) implements ProviderResult {
    }

    record Failure(String provider, long millis, String reason) implements ProviderResult {
    }
}
