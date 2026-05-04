// Gaurav Patel

import java.io.*;
import java.util.HashMap;

/**
 * LZW Encoder: compresses an ASCII text file into a .lzw binary using fixed N-bit codes.
 *
 * The encoder and decoder both start from the same 256-entry dictionary (all extended ASCII
 * single-character strings), then independently build identical dictionaries from the data
 * stream alone - so the dictionary never needs to be transmitted.
 *
 * Output: each integer code written as exactly 2 bytes in UTF-16BE (big-endian, no BOM).
 *
 * Usage: java Encoder <input_file> <bit_length>
 *   bit_length: integer in range 9–16; dictionary capacity = 2^bit_length
 */
public class Encoder {

    public static void main(String[] args) throws IOException {
        if (args.length < 2) {
            System.err.println("Usage: java Encoder <input_file> <bit_length>");
            System.exit(1);
        }

        String inputFile = args[0];
        int bitLength    = Integer.parseInt(args[1]);
        int maxTableSize = 1 << bitLength; // 2^bitLength — hard cap on dictionary entries

        // Output filename: strip any extension, then append .lzw
        int dotIndex   = inputFile.lastIndexOf('.');
        String base    = (dotIndex == -1) ? inputFile : inputFile.substring(0, dotIndex);
        String outFile = base + ".lzw";

        // Encoder dictionary maps string → code. Pre-loaded with all 256 single-char entries.
        // HashMap gives O(1) average containsKey, which fires on every input character.
        HashMap<String, Integer> table = new HashMap<>(512);
        for (int i = 0; i < 256; i++) {
            table.put(String.valueOf((char) i), i);
        }

        try (InputStreamReader reader = new InputStreamReader(
                 new BufferedInputStream(new FileInputStream(inputFile)), "UTF-8");
             OutputStreamWriter writer = new OutputStreamWriter(
                 new BufferedOutputStream(new FileOutputStream(outFile)), "UTF-16BE")) {

            // Codes 0–255 are pre-assigned; multi-char strings start at 256.
            int nextCode = 256;
            String string = null; // current accumulated match; null before first symbol
            int c;

            while ((c = reader.read()) != -1) {
                String symbol    = String.valueOf((char) c);
                // When string is null (very first symbol), candidate reduces to the symbol
                // itself, which is always in the table — so the else branch never fires here.
                String candidate = (string == null) ? symbol : string + symbol;

                if (table.containsKey(candidate)) {
                    // Extend the current match greedily.
                    string = candidate;
                } else {
                    // Longest match found: emit its code, register the new string, reset.
                    writer.write(table.get(string));
                    if (table.size() < maxTableSize) {
                        table.put(candidate, nextCode++);
                    }
                    string = symbol;
                }
            }

            // Emit the code for whatever string was being accumulated at EOF.
            if (string != null) {
                writer.write(table.get(string));
            }
        }
    }
}
