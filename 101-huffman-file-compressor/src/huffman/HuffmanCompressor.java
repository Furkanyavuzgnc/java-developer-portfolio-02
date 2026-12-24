// 101-HuffmanCompressor.java
// Author: Furkan Yavuz Genç
// Description: Compresses and restores files. The file is read twice: first
// for counting, then for writing.

package huffman;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.CRC32;

public class HuffmanCompressor {

    // The first four bytes identify the format: "HUF1".
    private static final int MAGIC = 0x48554631;
    private static final int SYMBOLS = 256;

    /*
     * File format:
     *   4 bytes    "HUF1"
     *   8 bytes    size of the original file
     *   8 bytes    CRC-32 checksum of the original file
     *   256 bytes  code length of each byte value
     *   rest       the codes
     */
    public void compress(Path source, Path target) throws IOException {

        requireDifferentFiles(source, target);

        long[] frequencies = new long[SYMBOLS];
        long size = 0;
        CRC32 checksum = new CRC32();

        try (InputStream input = new BufferedInputStream(Files.newInputStream(source))) {
            for (int value; (value = input.read()) >= 0; size++) {
                frequencies[value]++;
                checksum.update(value);
            }
        }

        int[] lengths = CodeLengths.fromFrequencies(frequencies);
        CanonicalCode code = new CanonicalCode(lengths);

        try (InputStream input = new BufferedInputStream(Files.newInputStream(source));
             DataOutputStream output = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(target)))) {

            output.writeInt(MAGIC);
            output.writeLong(size);
            output.writeLong(checksum.getValue());

            for (int length : lengths) {
                output.writeByte(length);
            }

            BitOutput bits = new BitOutput(output);

            for (int value; (value = input.read()) >= 0; ) {
                code.write(value, bits);
            }

            bits.finish();
        }
    }

    public void decompress(Path source, Path target) throws IOException {

        requireDifferentFiles(source, target);

        try (DataInputStream input = new DataInputStream(new BufferedInputStream(Files.newInputStream(source)))) {

            // Check the header before the target file is created.
            if (Files.size(source) < 4 || input.readInt() != MAGIC) {
                throw new IOException("This file was not created by this program.");
            }

            long size = input.readLong();
            long expected = input.readLong();
            int[] lengths = new int[SYMBOLS];

            for (int i = 0; i < SYMBOLS; i++) {
                lengths[i] = input.readUnsignedByte();
            }

            CanonicalCode code = new CanonicalCode(lengths);
            BitInput bits = new BitInput(input);
            CRC32 checksum = new CRC32();

            try (OutputStream output = new BufferedOutputStream(Files.newOutputStream(target))) {
                for (long i = 0; i < size; i++) {
                    int value = code.read(bits);
                    checksum.update(value);
                    output.write(value);
                }
            }

            if (checksum.getValue() != expected) {
                throw new IOException("The checksum is wrong. The compressed file is damaged.");
            }
        }
    }

    // Opening a file for writing empties it, so the source would be lost.
    private static void requireDifferentFiles(Path source, Path target) throws IOException {
        if (Files.exists(target) && Files.isSameFile(source, target)) {
            throw new IOException("The source and the target must be different files.");
        }
    }

    // Returns the code of each character of a short text, for the demonstration.
    public static Map<Character, String> codesFor(String text) throws IOException {

        long[] frequencies = new long[Character.MAX_VALUE + 1];
        text.chars().forEach(symbol -> frequencies[symbol]++);

        CanonicalCode code = new CanonicalCode(CodeLengths.fromFrequencies(frequencies));
        Map<Character, String> codes = new TreeMap<>();

        for (int symbol = 0; symbol < frequencies.length; symbol++) {
            if (frequencies[symbol] > 0) {
                codes.put((char) symbol, code.codeOf(symbol));
            }
        }

        return codes;
    }
}
