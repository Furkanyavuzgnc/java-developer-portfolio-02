// 121-FilterSize.java
// Author: Furkan Yavuz Genç
// Description: Calculates the best size of a filter with the known formulas.

package bloom;

public record FilterSize(long bits, int hashes) {

    // 256 MB
    private static final long MAX_BITS = 1L << 31;

    /*
     * n = expected values, p = accepted error rate
     *
     *   bits   = -n * ln(p) / ln(2)^2
     *   hashes = bits / n * ln(2)
     */
    public static FilterSize of(long expectedValues, double errorRate) {

        if (expectedValues < 1) {
            throw new IllegalArgumentException("At least one value must be expected.");
        }
        if (!(errorRate > 0 && errorRate < 1)) {
            throw new IllegalArgumentException("The error rate must be between 0 and 1.");
        }

        double ln2 = Math.log(2);
        double bits = Math.ceil(-expectedValues * Math.log(errorRate) / (ln2 * ln2));

        if (bits > MAX_BITS) {
            throw new IllegalArgumentException("The filter would need more than 256 MB.");
        }

        // Complete long values are used, so no bit is wasted.
        long rounded = Math.max(64, Math.ceilDiv((long) bits, 64) * 64);
        int hashes = (int) Math.clamp(Math.round((double) rounded / expectedValues * ln2), 1, 30);
        return new FilterSize(rounded, hashes);
    }
}
