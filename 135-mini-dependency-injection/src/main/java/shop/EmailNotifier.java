// 135-EmailNotifier.java
// Author: Furkan Yavuz Genç
// Description: Pretends to send emails.

package shop;

import inject.Component;

@Component
public class EmailNotifier implements Notifier {

    @Override
    public void send(String customer, String text) {
        System.out.println("  [email to " + customer + "] " + text);
    }
}
