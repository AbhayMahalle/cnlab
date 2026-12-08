#include <iostream>
#include <string>
using namespace std;

// Even parity Hamming code: 2^r >= m+r+1. Positions counted from right.
// Parity at powers of two. Corrects ONE bit; not general multi-bit correction.
int main() {
    string data, received;
    cout << "Enter data bits (1-8, use 7/8 for ASCII): "; cin >> data;
    int m = data.size(), r = 0, h[13] = {0};
    if (m < 1 || m > 8 || data.find_first_not_of("01") != string::npos) return 1;
    while ((1 << r) < m+r+1) r++;
    int n = m+r, j = m-1;

    // Sender: insert data, skipping powers of 2, then calculate parity.
    for (int i = 1; i <= n; i++)
        if (i & (i-1)) h[i] = data[j--]-'0';
    for (int p = 1; p <= n; p *= 2)
        for (int i = 1; i <= n; i++)
            if ((i & p) && i != p) h[p] ^= h[i];
    cout << "Sent code: ";
    for (int i = n; i >= 1; i--) cout << h[i];

    // Receiver: paste same code or change one bit to simulate an error.
    cout << "\nReceived code: "; cin >> received;
    if (received.size() != (size_t)n || received.find_first_not_of("01") != string::npos) return 1;
    for (int i = 1; i <= n; i++) h[i] = received[n-i]-'0';
    int error = 0;
    for (int p = 1; p <= n; p *= 2) {
        int parity = 0;
        for (int i = 1; i <= n; i++) if (i & p) parity ^= h[i];
        if (parity) error += p;
    }
    if (error > n) { cout << "Invalid syndrome\n"; return 1; }
    if (error == 0) cout << "No error detected\n";
    else { cout << "Error at position " << error << endl; h[error] ^= 1; }
    cout << "Corrected code: ";
    for (int i = n; i >= 1; i--) cout << h[i];
    cout << "\nRecovered data: ";
    for (int i = n; i >= 1; i--) if (i & (i-1)) cout << h[i];
    cout << endl;
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 03 - Error Detection and Correction using
                          Hamming Code (7/8-bit ASCII) + Wireshark Demo
- Aim                   : Write a C++ program for error detection and correction
                          for 7/8-bit ASCII codes using Hamming Code, and
                          demonstrate packet capture using Wireshark.
- Purpose of Program    : Encodes 1-8 data bits (7 or 8 bits for ASCII) with
                          even-parity Hamming check bits, accepts a received
                          codeword, computes the syndrome, detects/corrects a
                          single-bit error, and recovers the original data bits.
- Role of Current File  : Combined local Sender + Receiver simulation
                          (Hamming.cpp).

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Hamming Code: Forward Error Correction (FEC) block code invented by Richard
   Hamming that can detect up to 2-bit errors and detect + correct any 1-bit
   error without retransmission.
2. Relevant OSI Layer: Layer 2 - Data Link Layer (error control).
3. Redundant (Parity) Bits Formula:
   - Minimum parity bits `r` for `m` data bits must satisfy:
     2^r >= m + r + 1
   - Total codeword length: n = m + r.
   - For 7-bit ASCII (m = 7): r = 4 (since 2^4 = 16 >= 7+4+1 = 12) -> n = 11.
   - For 8-bit ASCII (m = 8): r = 4 (since 2^4 = 16 >= 8+4+1 = 13) -> n = 12.
4. Bit Positioning (1-indexed from right/LSB):
   - Parity bits sit at powers of 2: positions 1, 2, 4, 8, ...
   - Data bits fill all remaining non-power-of-2 positions: 3, 5, 6, 7, 9, ...
5. Even Parity Rule & Syndrome:
   - Parity bit `p` covers all positions `i` whose binary representation has
     bit `p` set (`(i & p) != 0`).
   - At receiver, recompute parity for each `p`. Failed parity checks are added
     to form the syndrome (`error`).
   - Syndrome = 0 -> No error detected.
   - Syndrome != 0 -> Indicates exact 1-based bit position from right to flip.
6. Advantages & Disadvantages:
   - Advantage: Corrects single-bit error immediately without retransmission
     (useful where RTT is high or no reverse channel exists).
   - Disadvantage: Higher overhead for small data words; standard Hamming code
     cannot reliably correct 2-bit or burst errors (use CRC + ARQ for bursts).
7. Hamming vs CRC:
   - Hamming: Error detection + single-bit correction (FEC); best for random
     single-bit errors.
   - CRC: Error detection only (needs ARQ retransmission); best for burst
     errors.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Input & Parity Count:
   - Reads `data` string; `m = data.size()`. Validates `1 <= m <= 8` and only
     '0'/'1' characters (array `h[13]` holds up to n = 12 bits at indices 1..12).
   - Loop `while ((1 << r) < m + r + 1) r++;` finds minimum parity bits `r`.
   - `n = m + r` is codeword length.
2. Sender Logic (Encoding):
   - Places `data` bits right-to-left (`j = m - 1` down to `0`) into `h[i]` for
     non-power-of-2 positions (`if (i & (i - 1))` is true when `i` is NOT a
     power of 2).
   - For each parity position `p = 1, 2, 4, 8...` (`p <= n`): XORs all `h[i]`
     where `(i & p) && i != p` into `h[p]` (even parity).
   - Prints `Sent code` from `i = n` down to `1` (MSB to LSB).
3. Receiver Logic (Detection & Correction):
   - Reads `received` string of exact length `n` (binary only) and loads bits
     into `h[1..n]` from right to left (`h[i] = received[n - i] - '0'`).
   - For each parity position `p`, XORs all bits with `(i & p)`. If result
     `parity != 0`, adds `p` to `error` (syndrome).
   - Checks `if (error > n)` (multi-bit error out of range -> `"Invalid syndrome"`).
   - If `error == 0`: `"No error detected"`.
   - Else: prints `"Error at position " << error` and flips bit using
     `h[error] ^= 1;`.
   - Prints `Corrected code` (`n` down to `1`) and extracts `Recovered data`
     (only positions where `i & (i - 1)` is non-zero).
4. Hinglish Memory Tricks:
   - "2^r >= m + r + 1 se r nikalo; 2 ki power (1, 2, 4, 8) pe parity bithao."
   - "`i & (i - 1)` non-zero matlab data bit; zero matlab power-of-2 parity bit."
   - "`i & p` check karke XOR karo; jo parity fail ho unka sum = error position!"
5. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Limited to `1..8` data bits (`h[13]` supports max `n = 12`).
   - Standard Hamming cannot correct 2-bit or multi-bit errors (a 2-bit error
     either flips a wrong bit or prints `"Invalid syndrome"` if `error > n`).
   - Invalid input (wrong length or non-binary characters) silently exits with
     `return 1` without printing an error message.
   - Does not create real network packets itself; Wireshark demo must be done
     separately via `14_Wireshark`.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites:
   - `g++` compiler (MinGW on Windows / GNU g++ on Linux).
   - For Wireshark demo: Java JDK (`javac`, `java`) + `14_Wireshark` folder +
     Wireshark.
2. Compile & Run (in `03_Hamming` folder):
   - Windows:
     g++ Hamming.cpp -o Hamming.exe
     .\Hamming.exe
   - Linux / Ubuntu:
     g++ Hamming.cpp -o hamming
     ./hamming
3. Separate Wireshark Transport Demo (Two Terminals in `14_Wireshark` folder):
   - Note: `Hamming.cpp` runs locally in one terminal. To send its codeword
     over UDP and capture it in Wireshark:
     Compile in `14_Wireshark`:
       javac UDPReceiver.java UDPSender.java
     Terminal 1 (Receiver - start FIRST):
       java UDPReceiver 5503
     Terminal 2 (Sender - start SECOND, same PC via 127.0.0.1):
       java UDPSender 127.0.0.1 5503 "010010100100"
     (Replace the quoted codeword with your generated or corrupted codeword,
      then paste the received payload into `Hamming.exe` at `Received code:`.)
4. How to Stop:
   - Program terminates automatically after printing `Recovered data`.
   - Use `Ctrl + C` to abort early.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Case 1 - No Error (8-bit ASCII 'A' = 01000001):
1. Enter data bits (1-8, use 7/8 for ASCII): 01000001
   Meaning: 8-bit ASCII binary for 'A' (65). Needs r = 4 parity bits -> 12-bit
   codeword (`010010000100`).
2. Received code: 010010000100
   Meaning: Exact same 12-bit codeword (no bit flipped during transmission).

Case 2 - Single-Bit Error (bit 6 from right flipped: 0 -> 1):
1. Enter data bits (1-8, use 7/8 for ASCII): 01000001
   Meaning: 8-bit ASCII data.
2. Received code: 010010100100
   Meaning: Bit at position 6 (counting from right, 1-based) changed from 0 to 1.

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
Case 1 (No Error):
Enter data bits (1-8, use 7/8 for ASCII): 01000001
Sent code: 010010000100
Received code: 010010000100
No error detected
Corrected code: 010010000100
Recovered data: 01000001

Case 2 (Single-Bit Error at Position 6):
Enter data bits (1-8, use 7/8 for ASCII): 01000001
Sent code: 010010000100
Received code: 010010100100
Error at position 6
Corrected code: 010010000100
Recovered data: 01000001

How to Verify Success:
- `Recovered data` matches the original input `data` (`01000001`), and
  `Error at position 6` matches the flipped bit position (counted from right).

================================================================================
G. WIRESHARK INSTRUCTIONS (SEPARATE UDP TRANSPORT DEMO)
================================================================================
1. Interface Selection:
   - Windows: Select `Adapter for loopback traffic capture` (Npcap Loopback).
   - Linux/Ubuntu: Select `lo` (Loopback).
   - Over two LAN PCs: Select the active Ethernet/Wi-Fi adapter and replace
     `127.0.0.1` with Receiver's LAN IP.
2. Capture Timing:
   - Start Wireshark capture BEFORE running `java UDPSender ...` in `14_Wireshark`.
3. Display Filter:
   - `udp.port == 5503`
4. Packets & Fields to Observe:
   - Single UDP datagram from Sender's ephemeral port to destination port `5503`.
   - IPv4 header: Source IP `127.0.0.1`, Dest IP `127.0.0.1`, Protocol `UDP (17)`.
   - UDP header: Source Port, Destination Port `5503`, Length (`8 + codeword length`).
   - Data / Payload pane: Shows ASCII codeword string (e.g., `010010100100`).
5. Simulated vs Actual Loss/Error:
   - Bit errors are simulated manually by altering one bit in the string passed
     to `UDPSender` (or typed at `Received code:`). Localhost UDP does not
     normally corrupt bits in transit.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. What is the formula to find the number of parity bits `r` in Hamming code?
A1. 2^r >= m + r + 1, where `m` is the number of data bits.
Q2. For 7-bit and 8-bit ASCII, how many parity bits are required?
A2. Both require r = 4 parity bits (total 11 bits for m=7, 12 bits for m=8).
Q3. At which positions are parity bits placed?
A3. At powers of 2: 1, 2, 4, 8, ... (counted 1-based from the right/LSB).
Q4. What is the Hamming distance of standard single-error-correcting Hamming
    code?
A4. Minimum Hamming distance d_min = 3 (detects up to 2 errors, corrects 1).
Q5. What is a syndrome in Hamming code?
A5. The binary number formed by the failed parity check results; its decimal
    value gives the 1-based position of the corrupted bit (0 means no error).
Q6. Does this program use even parity or odd parity?
A6. Even parity (each parity group's total number of 1s is made even via XOR).
Q7. What happens if two bits are flipped in the received codeword?
A7. Standard Hamming cannot correct 2-bit errors; it gives a misleading
    syndrome (either flips a wrong bit or prints "Invalid syndrome").
Q8. Why does the code check `i & (i - 1)`?
A8. For any positive integer `i`, `i & (i - 1) == 0` iff `i` is a power of 2
    (parity position). Non-zero means `i` is a data bit position.
Q9. Why do we use `14_Wireshark` for Wireshark capture in Experiment 3?
A9. Because `Hamming.cpp` is a local console simulation with no sockets;
    `UDPSender`/`UDPReceiver` transmits the generated codeword as a real packet.
Q10. When is Hamming code preferred over CRC?
A10. When single-bit error correction without retransmission (FEC) is needed,
     such as in memory ECC or high-latency simplex/satellite links.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. Program exits immediately with no output after `Enter data bits`:
   - Input length was < 1 or > 8, or contained characters other than `0` and `1`.
2. Program exits immediately after `Received code`:
   - Length of `received` did not equal `n = m + r`, or contained non-binary
     characters. Count exact bits printed in `Sent code`.
3. Wrong error position reported when flipping a bit:
   - Positions in Hamming code are counted 1-based from the RIGHT (LSB), not
     from the left!
4. `Invalid syndrome` printed:
   - More than one bit was altered (2+ bit error), producing a syndrome > `n`.
5. No packets visible in Wireshark during UDP demo:
   - Wrong interface selected (must be Loopback `lo` / `Npcap Loopback` for
     `127.0.0.1`), or capture started after `UDPSender` already sent the packet.
================================================================================
*/
