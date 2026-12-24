// 094-Notifier.java
// Author: Furkan Yavuz Genç
// Description: Sends messages to customers.

package billing;

public interface Notifier {

    void send(String email, String message);
}
