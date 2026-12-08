#include <iostream>
#include <string>
using namespace std;

// Modulo-2 division: same bits -> 0, different -> 1 (XOR).
string divide(string data, string gen) {
    int n = data.size(), m = gen.size();
    for (int i = 0; i <= n-m; i++) {
        if (data[i] == '1') {
            for (int j = 0; j < m; j++) {
                if (data[i+j] == gen[j]) data[i+j] = '0';
                else data[i+j] = '1';
            }
        }
    }
    return data.substr(n-m+1);
}

// CRC detects errors. Retransmission is needed for recovery.
int main() {
    string data, gen, received;
    cout << "Data bits: "; cin >> data;
    cout << "Generator: "; cin >> gen;
    if (data.empty() || gen.size() < 2 || gen.front() != '1' || gen.back() != '1' ||
        data.find_first_not_of("01") != string::npos || gen.find_first_not_of("01") != string::npos) return 1;
    int r = gen.size()-1;
    // Sender: append r zeros, divide, append remainder to original data.
    string crc = divide(data + string(r,'0'), gen);
    string code = data + crc;
    cout << "CRC: " << crc << "\nSent code: " << code << endl;
    // Receiver: divide directly; do NOT append zeros again.
    cout << "Received code: "; cin >> received;
    if (received.size() != code.size() || received.find_first_not_of("01") != string::npos) return 1;
    string rem = divide(received,gen);
    cout << "Remainder: " << rem << endl;
    if (rem == string(r,'0')) cout << "No error detected\n";
    else cout << "Error detected - retransmit\n";
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 04 - Error Detection using Cyclic Redundancy
                          Check (CRC) + Wireshark Demo
- Aim                   : Write a C++ program for error detection using CRC and
                          demonstrate packet capture traces using Wireshark.
- Purpose of Program    : Computes CRC remainder using Modulo-2 binary division
                          at the sender, appends it to data, and verifies the
                          received codeword at the receiver.
- Role of Current File  : Combined local Sender + Receiver CRC simulator
                          (CRC.cpp).

================================================================================
B. IMPORTANT THEORY
================================================================================
1. CRC (Cyclic Redundancy Check): Powerful error-detection method based on
   polynomial (Modulo-2) binary division.
2. Relevant OSI Layer: Layer 2 - Data Link Layer (used in Ethernet FCS, HDLC,
   Wi-Fi).
3. Modulo-2 Arithmetic:
   - Addition and subtraction both equal bitwise XOR (no carries, no borrows):
     0 XOR 0 = 0, 1 XOR 1 = 0, 0 XOR 1 = 1, 1 XOR 0 = 1.
4. CRC Algorithm Steps:
   - Let generator `G` have length `m` (degree `r = m - 1`).
   - Sender: Append `r` zeros (`0` bits) to original data `D` -> `D * 2^r`.
   - Divide `(D + r zeros)` by `G` using Modulo-2 division to get `r`-bit
     remainder `R` (the CRC).
   - Transmitted codeword: `T = D + R` (original data followed by `R`).
   - Receiver: Divide received codeword `T'` directly by `G` (do NOT append
     zeros again).
   - If remainder == all zeros (`00...0`) -> No error detected (accept).
   - If remainder != 0 -> Error detected; discard frame and request retransmission.
5. Generator Polynomial Rules:
   - Must start and end with `1` (degree >= 1, coefficient of x^0 = 1 and x^r = 1)
     so it detects all single-bit errors and odd numbers of bit errors (if
     divisible by x+1).
   - Standard polynomials: CRC-8, CRC-16, CRC-32 (IEEE 802.3 Ethernet).
6. CRC vs Hamming vs Checksum:
   - CRC: Detects burst errors very reliably; does NOT correct errors (relies
     on ARQ retransmission).
   - Hamming: Corrects 1-bit errors directly (FEC), weaker on burst errors.
   - Checksum (TCP/UDP): Uses 1's complement addition; simpler/faster in
     software, weaker error detection than CRC.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Helper Function `divide(string data, string gen)`:
   - `n = data.size()`, `m = gen.size()`.
   - Loops `i` from `0` to `n - m`:
     - Whenever current leading bit `data[i] == '1'`, XORs `gen` of length `m`
       with `data[i .. i+m-1]` (`same -> '0'`, `different -> '1'`).
     - If `data[i] == '0'`, skips (equivalent to XORing with 0).
   - Returns `data.substr(n - m + 1)`, which is the final `(m - 1)`-bit = `r`-bit
     remainder.
2. Sender Section in `main()`:
   - Reads `data` and `gen`.
   - Validates: `data` non-empty, `gen.size() >= 2`, `gen.front() == '1'`,
     `gen.back() == '1'`, and both contain only `'0'`/`'1'`. Otherwise `return 1`.
   - `r = gen.size() - 1`.
   - Computes `crc = divide(data + string(r, '0'), gen)`.
   - Forms `code = data + crc` and prints `CRC` and `Sent code`.
3. Receiver Section in `main()`:
   - Reads `received` codeword; validates `received.size() == code.size()` and
     binary-only digits.
   - Computes `rem = divide(received, gen)` WITHOUT appending zeros.
   - If `rem == string(r, '0')` prints `"No error detected"`, else prints
     `"Error detected - retransmit"`.
4. Hinglish Memory Tricks:
   - "`r = gen.size() - 1`; Sender `r` zeros lagake divide karta hai, aur
     remainder ko ORIGINAL data ke peeche chipkata hai."
   - "Receiver sidha `received` ko divide karta hai (dubara zeros nahi lagane)."
   - "Remainder 0 -> pass; non-zero -> error, retransmit karo!"
5. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Cannot correct errors; only detects and asks for retransmission.
   - On invalid input (non-binary char, generator not starting/ending with `'1'`,
     or `received` length != `code` length), silently exits with `return 1`.
   - A multi-bit error pattern that happens to be an exact multiple of `gen`
     gives remainder `0` ("No error detected" means undetected, not mathematical
     proof of zero corruption).
   - Does not send packets on the network itself; Wireshark capture requires
     using `14_Wireshark` (`UDPSender`/`UDPReceiver`).

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites:
   - `g++` compiler (MinGW on Windows / GNU g++ on Linux).
   - For Wireshark demo: Java JDK (`javac`, `java`) + `14_Wireshark` + Wireshark.
2. Compile & Run (in `04_CRC` folder):
   - Windows:
     g++ CRC.cpp -o CRC.exe
     .\CRC.exe
   - Linux / Ubuntu:
     g++ CRC.cpp -o crc
     ./crc
3. Separate Wireshark Transport Demo (Two Terminals in `14_Wireshark` folder):
   - Compile in `14_Wireshark`:
     javac UDPReceiver.java UDPSender.java
   - Terminal 1 (Receiver - start FIRST):
     java UDPReceiver 5504
   - Terminal 2 (Sender - start SECOND, same PC via 127.0.0.1):
     java UDPSender 127.0.0.1 5504 "111001100110"
   - Replace the quoted codeword with your generated or altered codeword, then
     paste the received payload into `CRC.exe` at `Received code:`.
4. How to Stop:
   - Program terminates automatically after printing the verification result.
   - Use `Ctrl + C` to abort early.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Case 1 - Error-Free Transmission:
1. Data bits: 11100110
   Meaning: 8-bit original data message to protect with CRC.
2. Generator: 11001
   Meaning: 5-bit generator polynomial (x^4 + x^3 + 1), degree r = 4.
3. Received code: 111001100110
   Meaning: Unaltered 12-bit codeword (8 data bits + 4 CRC bits `0110`).

Case 2 - Corrupted Transmission (bit 6 from left flipped: 1 -> 0):
1. Data bits: 11100110
2. Generator: 11001
3. Received code: 111000100110
   Meaning: Received codeword with 1-bit error injected to test detection.

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
Case 1 (No Error):
Data bits: 11100110
Generator: 11001
CRC: 0110
Sent code: 111001100110
Received code: 111001100110
Remainder: 0000
No error detected

Case 2 (Corrupted Codeword):
Data bits: 11100110
Generator: 11001
CRC: 0110
Sent code: 111001100110
Received code: 111000100110
Remainder: 1111
Error detected - retransmit

How to Verify Success:
- Unaltered `Sent code` gives `Remainder: 0000` and `No error detected`.
- Any single-bit flip in `Received code` gives non-zero remainder and
  `Error detected - retransmit`.

================================================================================
G. WIRESHARK INSTRUCTIONS (SEPARATE UDP TRANSPORT DEMO)
================================================================================
1. Interface Selection:
   - Windows: `Adapter for loopback traffic capture` (Npcap Loopback).
   - Linux/Ubuntu: `lo`.
   - Two LAN PCs: Active Ethernet/Wi-Fi adapter with Receiver's LAN IP.
2. Capture Timing:
   - Start Wireshark capture BEFORE running `UDPSender`.
3. Display Filter:
   - `udp.port == 5504`
4. Packets & Fields to Observe:
   - 1 UDP packet from Sender ephemeral port to port `5504`.
   - IPv4 header: Src/Dst `127.0.0.1`, Protocol `UDP (17)`.
   - UDP header: Src port, Dst port `5504`, Length = `8 + 12 = 20` bytes.
   - UDP Payload: `111001100110` (or corrupted string).
5. Note on Ethernet FCS vs Program CRC:
   - Real Ethernet NICs also append a 32-bit CRC (FCS) at Layer 2, often
     stripped by the OS before Wireshark sees it (and absent on loopback).
   - Here, bit corruption is simulated manually in the payload string.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. What does CRC stand for and what is it used for?
A1. Cyclic Redundancy Check; used for error detection in Data Link Layer frames
    and storage systems.
Q2. Can standard CRC correct errors?
A2. No. Standard CRC only detects errors; recovery is done by discarding the
    frame and requesting retransmission (ARQ).
Q3. How many zero bits are appended to data before division?
A3. `r = generator length - 1` zero bits (equal to the degree of the generator
    polynomial).
Q4. Why must the generator start and end with 1?
A4. Starting with 1 ensures degree `r`; ending with 1 ensures `G` is not
    divisible by `x`, allowing detection of all single-bit errors and burst
    errors up to length `r`.
Q5. What arithmetic is used in CRC division?
A5. Modulo-2 arithmetic (bitwise XOR without carry or borrow).
Q6. Why doesn't the receiver append `r` zeros before dividing?
A6. Because the sender already appended the `r`-bit remainder `R` to the data.
    If there is no error, `(D * 2^r + R)` is exactly divisible by `G`.
Q7. What does a non-zero remainder at the receiver indicate?
A7. An error occurred during transmission; the frame must be retransmitted.
Q8. Does a zero remainder guarantee 100% that no error occurred?
A8. No, though highly unlikely, an error polynomial divisible by `G` yields a
    zero remainder and goes undetected.
Q9. What is the difference between CRC and Checksum?
A9. CRC uses polynomial Modulo-2 division (much stronger against burst errors);
    Checksum uses 1's complement addition (used in IP/TCP/UDP headers).
Q10. Where is CRC-32 used in real networks?
A10. In Ethernet II / IEEE 802.3 frames as the 4-byte Frame Check Sequence (FCS).

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. Program exits silently after entering `Generator`:
   - `gen` length was `< 2`, didn't start/end with `'1'`, or had non-binary
     characters. Example valid generator: `11001` or `1011`.
2. Program exits silently after entering `Received code`:
   - `received` length did not equal `data.size() + gen.size() - 1` or had
     non-binary characters.
3. Confusing `CRC` with `Sent code`:
   - `CRC` is only the `r`-bit remainder (`0110`); `Sent code` is `data + CRC`
     (`111001100110`). Paste `Sent code` (12 bits) at `Received code:`.
4. Compilation error with `front()` / `back()` on very old compilers:
   - Compile with C++11 or newer: `g++ -std=c++11 CRC.cpp -o CRC.exe`.
5. No packets visible in Wireshark during UDP demo:
   - Ensure Loopback interface is selected and `udp.port == 5504` filter matches
     the port used in `UDPReceiver` and `UDPSender`.
================================================================================
*/
