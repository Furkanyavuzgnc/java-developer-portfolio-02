// 130-TokenSettings.java
// Author: Furkan Yavuz Genç
// Description: The settings that start with "notes.jwt".

package notes.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("notes.jwt")
public record TokenSettings(String secret, int accessMinutes, int refreshDays) {
}
