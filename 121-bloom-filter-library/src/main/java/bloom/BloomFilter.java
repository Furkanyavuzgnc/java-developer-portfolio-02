// 121-BloomFilter.java
// Author: Furkan Yavuz Genç
// Description: A set that needs very little memory. It can say "certainly
// not" or "probably yes".

package bloom;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicLongArray;

// Several threads can use the filter at the same time. The bits are never
// cleared, therefore atomic "or" operations are enough and no lock is needed.
public final class BloomFilter<T> {

    private static final int MAGIC = 0x424C4F4D;
    private static final int VERSION = 1;

    private final AtomicLongArray words;
    private final long bits;
    private final int hashes;
    private final Funnel<? super T> funnel;

    private BloomFilter(AtomicLongArray words, int hashes, Funnel<? super T> funnel) {
        this.words = words;
        this.bits = 64L * words.length();
        this.hashes = hashes;
        this.funnel = funnel;
    }

    public static <T> BloomFilter<T> create(Funnel<? super T> funnel, long expectedValues, double errorRate) {
        FilterSize size = FilterSize.of(expectedValues, errorRate);
        return new BloomFilter<>(new AtomicLongArray((int) (size.bits() / 64)), size.hashes(), funnel);
    }

    // Returns true if the value was certainly not in the filter before.
    public boolean add(T value) {

        Hash hash = Hash.of(funnel.toBytes(value));
        boolean changed = false;

        for (int i = 0; i < hashes; i++) {
            long position = hash.position(i, bits);
            // For a long, << uses only the lowest 6 bits of the position.
            long mask = 1L << position;
            long before = words.getAndAccumulate((int) (position / 64), mask, (a, b) -> a | b);
            changed |= (before & mask) == 0;
        }

        return changed;
    }

    // false: the value was certainly never added
    // true:  the value was probably added
    public boolean mightContain(T value) {

        Hash hash = Hash.of(funnel.toBytes(value));

        for (int i = 0; i < hashes; i++) {
            long position = hash.position(i, bits);
            if ((words.get((int) (position / 64)) & 1L << position) == 0) {
                return false;
            }
        }

        return true;
    }

    // Afterwards this filter contains the values of both.
    public void merge(BloomFilter<T> other) {

        if (other.bits != bits || other.hashes != hashes) {
            throw new IllegalArgumentException("Only filters with the same size can be merged.");
        }

        for (int i = 0; i < words.length(); i++) {
            words.accumulateAndGet(i, other.words.get(i), (a, b) -> a | b);
        }
    }

    private long usedBits() {
        long used = 0;
        for (int i = 0; i < words.length(); i++) {
            used += Long.bitCount(words.get(i));
        }
        return used;
    }

    // The number of values can be estimated from the number of used bits.
    public long estimatedSize() {
        double free = 1 - (double) usedBits() / bits;
        return free == 0 ? Long.MAX_VALUE : Math.round(-(double) bits / hashes * Math.log(free));
    }

    // The current probability of a wrong "yes". It grows with every value.
    public double currentErrorRate() {
        return Math.pow((double) usedBits() / bits, hashes);
    }

    public long bits() {
        return bits;
    }

    public int hashes() {
        return hashes;
    }

    public void write(OutputStream output) throws IOException {
        DataOutputStream data = new DataOutputStream(output);
        data.writeInt(MAGIC);
        data.writeByte(VERSION);
        data.writeByte(hashes);
        data.writeInt(words.length());
        for (int i = 0; i < words.length(); i++) {
            data.writeLong(words.get(i));
        }
        data.flush();
    }

    // The same funnel as before must be used, otherwise nothing is found.
    public static <T> BloomFilter<T> read(InputStream input, Funnel<? super T> funnel) throws IOException {

        DataInputStream data = new DataInputStream(input);

        if (data.readInt() != MAGIC || data.readByte() != VERSION) {
            throw new IOException("This is not a saved bloom filter.");
        }

        int hashes = data.readByte();
        int length = data.readInt();

        if (hashes < 1 || hashes > 30 || length < 1 || length > 1 << 25) {
            throw new IOException("The saved bloom filter is damaged.");
        }

        // Read before creating the array. A damaged length then ends with an
        // error and does not reserve a lot of memory.
        byte[] content = data.readNBytes(length * Long.BYTES);

        if (content.length < length * Long.BYTES) {
            throw new IOException("The saved bloom filter is incomplete.");
        }

        long[] values = new long[length];
        ByteBuffer.wrap(content).asLongBuffer().get(values);
        return new BloomFilter<>(new AtomicLongArray(values), hashes, funnel);
    }
}
