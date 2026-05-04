// Gaurav Patel

import java.io.*;
import java.util.ArrayList;

/**
 * LZW Decoder: decompresses a .lzw file produced by Encoder back to the original text.
 *
 * The decoder reconstructs the encoder's dictionary entirely from the code stream:
 * it's always exactly one entry behind the encoder. That one-step lag is why a code
 * can arrive before the decoder has added it - the classic LZW edge case handled below.
 *
 * Input: .lzw file where each code is stored as 2 bytes in UTF-16BE (no BOM).
 *
 * Usage: java Decoder <encoded_file> <bit_length>
 *   bit_length must match the value used during encoding.
 */
public class Decoder {

    public static void main(String[] args) throws IOException {
        if (args.length < 2) {
            System.err.println("Usage: java Decoder <encoded_file> <bit_length>");
            System.exit(1);
        }

        String inputFile = args[0];
        int bitLength    = Integer.parseInt(args[1]);
        int maxTableSize = 1 << bitLength;

        // Strip the 4-char ".lzw" suffix and append _decoded.txt.
        String base    = inputFile.substring(0, inputFile.length() - 4);
        String outFile = base + "_decoded.txt";

        // Decoder dictionary maps code -> string. An ArrayList where index == code value
        // is a natural fit: codes are assigned sequentially, so add() always lands at
        // the correct index, and get(code) is O(1) indexed access with no hashing overhead.
        ArrayList<String> table = new ArrayList<>(maxTableSize);
        for (int i = 0; i < 256; i++) {
            table.add(String.valueOf((char) i));
        }

        try (InputStreamReader reader = new InputStreamReader(
                 new BufferedInputStream(new FileInputStream(inputFile)), "UTF-16BE");
             OutputStreamWriter writer = new OutputStreamWriter(
                 new BufferedOutputStream(new FileOutputStream(outFile)), "UTF-8")) {

            // Bootstrap: the first code is handled outside the loop because the loop
            // needs the previous string to build new table entries.
            int c = reader.read();
            if (c == -1) {
                return; // empty encoded file — nothing to decode
            }

            String string = table.get(c); // c is the 16-bit code value (0–65535)
            writer.write(string);

            while ((c = reader.read()) != -1) {
                int code = c;
                String newString;

                if (code >= table.size()) {
                    // The encoder just added this code in the previous iteration, so the
                    // decoder hasn't caught up yet. It can be proven that the only string
                    // this code could map to is STRING + STRING[0].
                    newString = string + string.charAt(0);
                } else {
                    newString = table.get(code);
                }

                writer.write(newString);

                // Mirror the encoder: add STRING + NEW_STRING[0] with the next sequential code.
                if (table.size() < maxTableSize) {
                    table.add(string + newString.charAt(0));
                }

                string = newString;
            }
        }
    }
}
