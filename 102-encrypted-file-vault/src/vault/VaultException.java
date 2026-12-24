// 102-VaultException.java
// Author: Furkan Yavuz Genç
// Description: A problem that the user should see, for example a wrong
// password.

package vault;

import java.io.IOException;

public class VaultException extends IOException {

    public VaultException(String message) {
        super(message);
    }
}
