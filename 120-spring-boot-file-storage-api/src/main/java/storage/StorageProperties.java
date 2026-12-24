// 120-StorageProperties.java
// Author: Furkan Yavuz Genç
// Description: The own settings from application.properties.

package storage;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;

@Validated
@ConfigurationProperties("storage")
public record StorageProperties(@NotNull Path folder, @Min(1) int maxVersions) {
}
