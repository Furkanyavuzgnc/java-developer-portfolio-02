// 117-DiscoveryListener.java
// Author: Furkan Yavuz Genç
// Description: Is informed when services come and go.

package discovery;

public interface DiscoveryListener {

    void appeared(ServiceInfo service);

    void disappeared(ServiceInfo service, String reason);
}
