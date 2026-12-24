// 135-SmsNotifier.java
// Author: Furkan Yavuz Genç
// Description: Pretends to send text messages.

package shop;

import inject.Component;

@Component
public class SmsNotifier implements Notifier {

    @Override
    public void send(String customer, String text) {
        System.out.println("  [sms to " + customer + "] " + text);
    }
}
