// 108-Slice.java
// Author: Furkan Yavuz Genç
// Description: One bar of the Gantt chart. The name is null when the CPU has
// nothing to do.

package scheduling;

public record Slice(String name, int start, int end) {
}
