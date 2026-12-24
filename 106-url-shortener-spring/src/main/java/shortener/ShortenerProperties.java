// 106-ShortenerProperties.java
// Author: Furkan Yavuz Genç
// Description: The own settings from application.properties.

package shortener;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

@ConfigurationProperties("shortener")
public record ShortenerProperties(URI baseUrl) {
}
