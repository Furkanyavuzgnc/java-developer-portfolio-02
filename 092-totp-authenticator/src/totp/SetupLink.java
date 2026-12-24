// 092-SetupLink.java
// Author: Furkan Yavuz Genç
// Description: Creates the otpauth link that authenticator apps normally
// read from a QR code.

package totp;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class SetupLink {

    private SetupLink() {
    }

    public static String create(String issuer, String account, byte[] secret, Totp totp) {

        return "otpauth://totp/" + encode(issuer) + ":" + encode(account)
                + "?secret=" + Base32.encode(secret)
                + "&issuer=" + encode(issuer)
                + "&algorithm=" + totp.algorithm()
                + "&digits=" + totp.digits()
                + "&period=" + totp.periodSeconds();
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
