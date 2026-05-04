# LZW Compression
**Gaurav Patel - 801426641 - gpatel23@charlotte.edu**
ITCS 6114/8114 - Programming Project 1

---

## Program Design

I implemented the Lempel-Ziv-Welch (LZW) lossless compression algorithm across two standalone Java programs: an encoder and a decoder. Both share the same core idea - the dictionary built during encoding does not need to be transmitted, because the decoder can reconstruct it independently from the code stream alone.

**Encoder (`Encoder.java`) - how it works:**

1. Initialize the dictionary with all 256 extended ASCII single-character strings (codes 0-255).
2. Read the input file one character at a time and greedily accumulate the longest string that has a code in the dictionary.
3. When a new character would extend the current string beyond any known dictionary entry:
   - Emit the code for the longest accumulated match.
   - Add the new (longer) string to the dictionary at the next sequential code index.
   - Reset the current string to the unmatched character.
4. After the input is exhausted, emit the code for whatever string was still being accumulated.
5. Write each emitted code as exactly 2 bytes in UTF-16BE format (big-endian, no byte-order mark). Multi-character strings start at code 256 and grow until the dictionary reaches its hard cap of `2^N` entries.

**Decoder (`Decoder.java`) - how it works:**

1. Initialize the same 256-entry dictionary (codes 0-255) that the encoder started with.
2. Read the first code from the `.lzw` file and output the string it maps to.
3. For each subsequent code:
   - If the code is already in the dictionary, look up and output its string.
   - If the code is not yet in the dictionary (the classic LZW edge case - the decoder is one step behind the encoder), construct the decoded string as `STRING + STRING[0]`, where `STRING` is the previously decoded string. Output that.
   - Add `STRING + NEW_STRING[0]` to the dictionary, mirroring what the encoder did at the same step.
4. Repeat until all codes are consumed.

---

## Data Structure Design

- **Encoder dictionary - `HashMap<String, Integer>` (string to code):** On every input character, the encoder checks whether the current accumulated string exists in the dictionary. This `containsKey` call is the innermost operation of the entire algorithm, so O(1) average-case lookup is important. I considered a trie, which would give better worst-case behavior and avoid rehashing growing strings, but the added implementation complexity is not justified for the input sizes in this assignment.

- **Decoder dictionary - `ArrayList<String>` (index equals code value):** The decoder needs the reverse mapping: given an integer code, retrieve the corresponding string. Since codes are assigned sequentially (256, 257, 258, ...), an `ArrayList` is a natural fit - `add()` always places the new string at the correct index, and `get(code)` is O(1) indexed access with no hashing overhead. A `HashMap<Integer, String>` would also work, but it carries unnecessary overhead when keys are contiguous integers starting at zero.

---

## File Breakdown

- `Encoder.java` - LZW encoder. Reads a named ASCII text file, builds the string-to-code dictionary on the fly using a `HashMap`, and writes the compressed output to a `.lzw` file in UTF-16BE binary format (2 bytes per code, no BOM).
- `Decoder.java` - LZW decoder. Reads a `.lzw` file, reconstructs the encoder's dictionary from the code stream using an `ArrayList`, and writes the recovered text to a `_decoded.txt` file.
- `README.md` - This file.

---

## What Works and What Doesn't

**What works:**

1. Full LZW encoding and decoding with user-specified bit length (9-16).
2. UTF-16BE binary output format is exact: each code stored as 2 bytes, big-endian, no BOM.
3. Dictionary initialized with all 256 extended ASCII characters (codes 0-255).
4. Hard cap at `2^N` dictionary entries - no additions once the cap is reached.
5. The undefined-code edge case in the decoder is handled correctly and explicitly.
6. Round-trip correctness verified on multiple inputs:
   - "abbbab" from the spec at N=12 (canonical example)
   - Single-character file at N=9
   - 200 repeated characters at N=12 (exercises the undefined-code path heavily)
   - Natural-language sentence at N=12
   - "abbbab" at the minimum bit length N=9

**Known limitations:**

1. The implementation routes all binary I/O through Java's character-based `InputStreamReader` and `OutputStreamWriter` with the UTF-16BE charset, which was not designed for raw binary data. If the dictionary grows large enough that codes land in the Unicode surrogate range (55296-57343, i.e., 0xD800-0xDFFF), Java's codec may mishandle them. This only becomes possible at N=16 with very large input files. The spec explicitly calls for UTF-16BE I/O, so I followed that instruction. For N <= 13 the codes never approach that range.
2. Variable-length coding (where code width grows from 9 bits upward as the dictionary expands) is not implemented, as the spec does not require it.

---

## Language and Compiler Version

- **Language:** Java, standard library only (no external dependencies).
- **Compiler:** OpenJDK 17+ recommended; compatible with Java 8 and later.
- **Check installed version:** `java -version`

---

## How to Compile and Run

### Step 1 - Compile both programs

```
javac Encoder.java
javac Decoder.java
```

### Step 2 - Encode a text file

```
java Encoder <input_file> <bit_length>
```

Example - encode `input1.txt` using 12-bit codes:

```
java Encoder input1.txt 12
```

Output: `input1.lzw` - the compressed binary file with each code stored as 2 bytes in UTF-16BE format (big-endian, no BOM). The output filename is always the input filename with its extension replaced by `.lzw`.

### Step 3 - Decode the compressed file

```
java Decoder <encoded_file> <bit_length>
```

Example:

```
java Decoder input1.lzw 12
```

Output: `input1_decoded.txt` - the reconstructed original text. The bit length passed to the decoder must match the value used during encoding. The output filename is always the input filename with `.lzw` removed and `_decoded.txt` appended.

### Step 4 - Verify correctness (Linux/macOS)

```
diff input1.txt input1_decoded.txt
```

No output from `diff` means the files are identical (perfect reconstruction).

### Optional - Inspect the encoded binary (Linux)

```
xxd -b input1.lzw
```

For "abbbab" encoded with any N >= 9, the expected byte output is:

```
00000000 01100001   (code 97  - 'a')
00000000 01100010   (code 98  - 'b')
00000001 00000001   (code 257 - 'bb')
00000001 00000000   (code 256 - 'ab')
```
