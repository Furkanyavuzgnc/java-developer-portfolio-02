// 106-LinkRequest.java
// Author: Furkan Yavuz Genç
// Description: The JSON for creating a link. The alias and the number of
// days are optional.

package shortener.link;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LinkRequest(
        @NotBlank @Size(max = 2000) String url,
        @Pattern(regexp = "[A-Za-z0-9_-]{4,16}", message = "must have 4 to 16 letters, digits, - or _") String alias,
        @Min(1) @Max(3650) Integer validDays) {
}
