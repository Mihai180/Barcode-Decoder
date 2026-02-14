# EAN-13 Barcode Decoder

A functional EAN-13 barcode decoder implemented in Scala.

This project implements a simplified barcode decoding pipeline that processes black-and-white images of EAN-13 barcodes and reconstructs the 13-digit product code using:

- Run-length encoding
- Ratio-based segment normalization
- Parity inference (L/G encoding detection)
- Check digit validation

The core logic is implemented in a purely functional style (no mutable state in decoding logic).

---

## Overview

EAN-13 barcodes encode 13 digits using a sequence of 95 bits structured as:

- Start guard (3 bits: `101`)
- 6 left digits (encoded using L or G patterns)
- Center guard (5 bits: `01010`)
- 6 right digits (encoded using R patterns)
- End guard (3 bits: `101`)

The first digit is not directly encoded in the bitstream. Instead, it is inferred from the parity pattern (L/G encoding) of the first six digits.

This project reconstructs the full 13-digit code and validates it using the official EAN-13 check digit formula.

---

## Decoding Pipeline

### 1. Run-Length Encoding

The binary row of pixels is grouped into consecutive segments of identical bits:

```
00011110 → [(3,0), (4,1), (1,0)]
```

This extracts bar thickness information from the image.

---

### 2. Segment Normalization

Segment widths are normalized into relative ratios using rational numbers.

Each digit is represented by 4 alternating bars and converted into:

```
(Bit, List[RatioInt])
```

Example:

```
[(3,0), (7,1), (1,0), (1,1)]
→ (0, [3/12, 7/12, 1/12, 1/12])
```

This makes the decoder robust to small distortions in barcode thickness.

---

### 3. Digit Matching

Each candidate digit segment is compared against standard L/G/R encodings.

The best match is selected using a distance metric:

- Sum of absolute differences between segment ratios
- Infinite penalty if bit polarity is incompatible

The closest encoding determines the recognized digit.

---

### 4. Parity Inference

The parity pattern (L/G sequence) of the first six digits determines the first digit of the barcode.

Example:

```
Parity pattern: LGGLLG
→ First digit: 5
```

If the parity combination is invalid, decoding fails.

---

### 5. Check Digit Validation

The last digit is validated using the official EAN-13 formula:

\[
C = (10 - (Σ w_i * c_i mod 10)) mod 10
\]

Where:

- Odd positions have weight 1
- Even positions have weight 3

If validation fails, the decoder returns `None`.

---

## Functional Design

The decoding logic is implemented in a purely functional style:

- Immutable data structures
- No side effects in core logic
- Higher-order functions
- Pattern matching
- Algebraic data types

Key components:

- `Decoder.scala` – core decoding algorithm
- `Types.scala` – domain types (Bit, Digit, Parity, RatioInt)
- `Parser.scala` – image preprocessing utilities
- `Converter.scala` – PPM → PBM conversion
- `MyBarcodes.scala` – example execution
- `Test.scala` – automated unit tests

---

## Project Structure

```
.
├── build.sbt
├── src/
│   ├── main/
│   │   └── scala/
│   │       ├── Converter.scala
│   │       ├── Decoder.scala
│   │       ├── Main.scala
│   │       ├── MyBarcodes.scala
│   │       ├── Parser.scala
│   │       └── Types.scala
│   └── test/
│       └── scala/
│           └── Test.scala
```

---

## Running the Project

### Run tests

```bash
sbt test
```

### Run main program

```bash
sbt run
```

Ensure barcode images in `.ppm` format are placed in the expected input directory.

---

## Example

For a valid EAN-13 barcode such as:

```
5901234123457
```

The decoder:

- Detects guard patterns
- Extracts left and right digit segments
- Infers parity digit
- Validates check digit
- Returns the full 13-digit code

---

## Technologies

- Scala
- sbt
- Functional Programming
- Rational arithmetic (custom RatioInt type)
- Image preprocessing

---

## Design Highlights

- Ratio-based distance matching improves robustness
- No hardcoded digit mappings for parity
- Composable transformation pipeline
- Fully testable pure core logic

---

## Future Improvements

- Error correction heuristics
- Noise filtering
- Multi-row sampling improvements
- Performance optimizations

---

## License

MIT License
