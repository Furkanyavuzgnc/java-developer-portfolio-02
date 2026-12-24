// 095-PortResult.java
// Author: Furkan Yavuz Genç
// Description: The result for one open port.

package scanner;

public record PortResult(int port, String service, String banner) {
}
