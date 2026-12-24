// 104-PoolStats.java
// Author: Furkan Yavuz Genç
// Description: A snapshot of the pool.

package pool;

public record PoolStats(int threads, int activeThreads, int queuedTasks, long completedTasks) {
}
