// 135-Provider.java
// Author: Furkan Yavuz Genç
// Description: Gets a component later, only when it is needed. This can also
// break a cycle.

package inject;

@FunctionalInterface
public interface Provider<T> {

    T get();
}
