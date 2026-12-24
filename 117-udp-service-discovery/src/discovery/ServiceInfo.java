// 117-ServiceInfo.java
// Author: Furkan Yavuz Genç
// Description: Describes a program that offers something on this computer.

package discovery;

import java.util.UUID;
import java.util.regex.Pattern;

// The id distinguishes two services with the same name.
public record ServiceInfo(UUID id, String name, String type, int port) {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,30}");

    public ServiceInfo {
        if (!NAME.matcher(name).matches() || !NAME.matcher(type).matches()) {
            throw new IllegalArgumentException("Name and type must have 1 to 30 letters, digits, - or _.");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("The port must be between 1 and 65535.");
        }
    }

    public static ServiceInfo create(String name, String type, int port) {
        return new ServiceInfo(UUID.randomUUID(), name, type, port);
    }
}
