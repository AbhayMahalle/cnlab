#include <bits/stdc++.h>
using namespace std;

// Physical layer: converts bits into voltage levels.
// Manchester: 0 high-low, 1 low-high.
int main() {
    string data;
    int choice, v = -5, ami = 5, diff = -5;
    cout << "Enter binary data: "; cin >> data;
    cout << "1.Unipolar  2.Polar  3.NRZI  4.AMI  5.Manchester  6.Diff Manchester\n";
    cout << "Choice: ";
    while(1) {
    cout << "Choice: ";
    if (!(cin >> choice) || choice < 1 || choice > 6) return 1;
    for (char b : data) {
        switch (choice) {
        case 1:
            if (b == '1') cout << "5 ";
            else cout << "0 ";
            break;
        case 2:
            if (b == '1') cout << "5 ";
            else cout << "-5 ";
            break;
        case 3: // Reverse on 1, retain on 0.
            if (b == '1') v = -v;
            cout << v << " ";
            break;
        case 4: // Alternate successive 1s.
            if (b == '1') { cout << ami << " "; ami = -ami; }
            else cout << "0 ";
            break;
        case 5:
            if (b == '0') cout << "(5,-5) ";
            else cout << "(-5,5) ";
            break;
        case 6: // Flip at start only for 0; middle flip always.
            if (b == '0') diff = -diff;
            cout << "(" << diff << ",";
            diff = -diff;
            cout << diff << ") ";
            break;
        default:
            return 1;
        }
        
    }
    cout << endl;
}
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 01 - Line Coding Techniques
- Aim                   : Write a C++ program to implement Unipolar NRZ, Polar
                          NRZ, NRZ-Inverted (NRZ-I), Bipolar (AMI), Manchester,
                          and Differential Manchester line encoding schemes.
- Purpose of Program    : Converts an input binary bitstring into corresponding
                          voltage level sequences (+5V, 0V, -5V) for each scheme.
- Role of Current File  : Standalone single-file Physical Layer encoder simulator
                          (LineCoding.cpp).

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Line Coding: Process of converting digital binary data (0s and 1s) into
   digital signals (voltage/current pulses) for transmission over a medium.
2. Relevant OSI Layer: Layer 1 - Physical Layer.
3. Schemes Implemented:
   - Unipolar NRZ: '1' -> +5V, '0' -> 0V. Simple, but has DC component and no
     clock synchronization for long strings of 0s/1s.
   - Polar NRZ (NRZ-L): '1' -> +5V, '0' -> -5V. Better noise immunity than
     unipolar, still suffers from DC component and baseline wander.
   - NRZ-I (NRZ Inverted): Transition (polarity inversion) occurs on '1'; no
     transition on '0'. Solves long 1s sync issue, not long 0s.
   - Bipolar AMI (Alternate Mark Inversion): '0' -> 0V; successive '1's
     alternate between +5V and -5V. Eliminates DC component; still loses sync
     on long runs of 0s.
   - Manchester: Mid-bit transition for every bit (self-synchronizing, no DC
     component). In this code: '0' -> (+5, -5) high-to-low; '1' -> (-5, +5)
     low-to-high (IEEE 802.3 convention). Requires double bandwidth.
   - Differential Manchester: Always has a mid-bit transition (for clock sync).
     Transition at start of bit interval if bit is '0'; no start transition if
     bit is '1' (in this code's convention).
4. Formulas & Metrics:
   - Baud Rate (Signal Rate) S = c * N * (1 / r), where N = data rate (bps),
     r = bits per signal element, c = case factor (avg 1/2).
   - Manchester / Diff. Manchester use 2 signal elements per bit (r = 1/2),
     so minimum bandwidth is 2x NRZ.
5. Comparison Summary:
   - DC Component: Present in Unipolar/Polar NRZ; absent in AMI, Manchester,
     Differential Manchester.
   - Self-Synchronization: Best in Manchester & Differential Manchester (always
     mid-bit transition).

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Variables:
   - `data` (string): Binary input string entered once at start (e.g., "010011").
   - `choice` (int): Menu selection (1 to 6).
   - `v` (int, init -5): Tracks current voltage level for NRZ-I.
   - `ami` (int, init 5): Tracks alternating polarity (+5/-5) for AMI '1' bits.
   - `diff` (int, init -5): Tracks starting level for Differential Manchester.
2. Input & Loop:
   - Reads `data` once via `cin >> data`.
   - Prints menu options 1..6 and enters an infinite `while(1)` loop so you can
     test multiple encoding techniques on the same `data` without restarting.
   - Inside `while(1)`, if `choice` is non-numeric or outside 1..6, returns 1.
3. Switch-Case Logic (for each char `b` in `data`):
   - Case 1 (Unipolar): `'1'` prints `"5 "`, else `"0 "`.
   - Case 2 (Polar): `'1'` prints `"5 "`, else `"-5 "`.
   - Case 3 (NRZ-I): If `'1'`, flips `v = -v` first, then prints `v`.
   - Case 4 (AMI): If `'1'`, prints `ami` first, then flips `ami = -ami`; `'0'`
     prints `"0 "`.
   - Case 5 (Manchester): `'0'` prints `"(5,-5) "`, `'1'` prints `"(-5,5) "`.
   - Case 6 (Diff Manchester): If `'0'`, flips `diff = -diff` at bit start;
     prints first half `diff`, then ALWAYS flips `diff = -diff` for mid-bit
     transition and prints second half.
4. Hinglish Memory Tricks:
   - NRZ-I: "Pehle palto (if 1), phir print karo." (Starts at v = -5)
   - AMI: "Pehle print karo, phir palto (only on 1)." (Starts at ami = +5)
   - Manchester: "Fix pair: 0 = (5,-5), 1 = (-5,5)."
   - Diff Manchester: "0 pe start flip, middle mein hamesha flip!" (Starts at
     diff = -5, so first flip on 0 gives +5 then mid-flip gives -5 -> (5,-5) or
     note: with diff=-5 initially, bit '0' flips diff to +5 -> (5,-5); bit '1'
     keeps -5 -> (-5,5)).
     Wait — check trace for "010011" with initial `diff = -5`:
     - bit '0': flips diff (-5 -> 5), prints (5,-5), diff is now -5
     - bit '1': no start flip (diff=-5), prints (-5,5), diff is now 5
     - bit '0': flips diff (5 -> -5), prints (-5,5), diff is now 5
     - bit '0': flips diff (5 -> -5), prints (-5,5), diff is now 5
     - bit '1': no start flip (diff=5), prints (5,-5), diff is now -5
     - bit '1': no start flip (diff=-5), prints (-5,5), diff is now 5
     Result: `(5,-5) (-5,5) (-5,5) (-5,5) (5,-5) (-5,5)`!
5. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Duplicate prompt: `cout << "Choice: ";` is printed twice on the first
     iteration (line 11 before `while(1)` and line 13 inside `while(1)`).
   - State carry-over across loop runs: `v`, `ami`, and `diff` are NOT reset
     inside `while(1)`. Running choice 3, 4, or 6 multiple times in a single
     program execution starts from the leftover polarity of the previous run.
   - No binary validation: Non-'0'/'1' characters in `data` are silently treated
     as '0' by the `else` branches.
   - Uses `#include <bits/stdc++.h>` (GCC/MinGW extension; not portable to MSVC).
   - Outputs numeric voltage levels only, not a graphical waveform.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites:
   - `g++` compiler (MinGW on Windows or GNU g++ on Linux/Ubuntu).
2. Open Folder in VS Code:
   - Open `CN_Lab/01_Line_Coding` in VS Code and open Terminal > New Terminal.
3. Compile Command:
   - Windows (PowerShell/CMD):
     g++ LineCoding.cpp -o LineCoding.exe
   - Linux / Ubuntu:
     g++ LineCoding.cpp -o encoding
4. Execute Command:
   - Windows:
     .\LineCoding.exe
   - Linux / Ubuntu:
     ./encoding
5. Paired / Same-PC Note:
   - Single standalone program (no Terminal 2 or localhost IP required).
6. How to Stop:
   - Enter any number outside 1-6 (e.g., `0` or `9`) at the `Choice:` prompt,
     or press `Ctrl + C`.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Input Order:
1. Enter binary data: 010011
   Meaning: 6-bit binary sequence to encode into voltage levels.
2. Choice: 1  (then 2, 3, 4, 5, 6 in subsequent prompts, or 0 to exit)
   Meaning:
   - 1 = Unipolar NRZ
   - 2 = Polar NRZ
   - 3 = NRZ-I (NRZ Inverted)
   - 4 = AMI (Bipolar Alternate Mark Inversion)
   - 5 = Manchester
   - 6 = Differential Manchester
   - Any other integer (e.g., 0) = Exit program cleanly (returns 1).

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
For binary data `010011` (testing each choice in a fresh run so initial state
is unchanged: v=-5, ami=5, diff=-5):

Enter binary data: 010011
1.Unipolar  2.Polar  3.NRZI  4.AMI  5.Manchester  6.Diff Manchester
Choice: Choice: 1
0 5 0 0 5 5
Choice: 2
-5 5 -5 -5 5 5
Choice: 3
-5 5 5 5 -5 5
Choice: 4
0 5 0 0 -5 5
Choice: 5
(5,-5) (-5,5) (5,-5) (5,-5) (-5,5) (-5,5)
Choice: 6
(5,-5) (-5,5) (-5,5) (-5,5) (5,-5) (-5,5)
Choice: 0

How to Verify Success:
- Program outputs exactly 6 voltage levels (or 6 pairs for Manchester/Diff
  Manchester) matching the encoding rules above, and terminates when `0` is
  entered. (Note: if you test choice 6 in the SAME run after running choice 6
  earlier, `diff` starts from its ending value instead of `-5`.)

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
- Not applicable directly: Line coding operates at the Physical Layer (Layer 1)
  as electrical voltage/optical transitions on the wire, below Ethernet/IP
  frames, and `LineCoding.cpp` does not open any network sockets.
- Wireshark captures Layer 2+ frames, not raw Physical Layer voltage levels.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Which OSI layer does line coding belong to?
A1. Physical Layer (Layer 1).
Q2. What is the difference between Unipolar and Polar encoding?
A2. Unipolar uses one polarity (+V and 0V); Polar uses both positive and
    negative polarities (+V and -V).
Q3. What is a DC component and why is it undesirable?
A3. Low-frequency/constant voltage average; it cannot pass through transformers
    or AC-coupled lines and wastes power.
Q4. Which encoding schemes in this experiment have zero DC component?
A4. Bipolar AMI, Manchester, and Differential Manchester (for equal 0/1 density
    or every bit in Manchester).
Q5. Why is Manchester encoding called self-synchronizing?
A5. Because every bit period has a guaranteed mid-bit transition used by the
    receiver to recover the clock.
Q6. What is the main disadvantage of Manchester encoding?
A6. It requires double the modulation rate (baud rate = 2x bit rate), needing
    twice the bandwidth of NRZ.
Q7. Differentiate between NRZ-I and Bipolar AMI.
A7. NRZ-I inverts voltage on '1' and keeps it same on '0' (two voltage levels);
    AMI alternates +V and -V on '1' and uses 0V for '0' (three voltage levels).
Q8. How does Differential Manchester represent 0 and 1?
A8. Always transitions in the middle of the bit; in this implementation, '0'
    also has a transition at the start of the bit, while '1' does not.
Q9. What is baseline wander?
A9. Drift in the receiver's reference voltage level caused by long sequences of
    identical voltage levels (e.g., long 0s or 1s in NRZ).
Q10. How is baud rate related to bit rate in Manchester vs Polar NRZ?
A10. In Polar NRZ, baud rate equals bit rate (1 signal element/bit). In
     Manchester, baud rate is 2x bit rate (2 signal elements/bit).

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `g++` is not recognized:
   - Install MinGW / GCC and add its `bin` folder to the system PATH, then
     reopen VS Code terminal.
2. `#include <bits/stdc++.h>` not found (on non-GCC compilers like MSVC):
   - Use `g++` (MinGW/GNU C++) as required in this lab, not `cl.exe`.
3. Duplicate `Choice: Choice:` prompt on startup:
   - Normal behavior of the preserved source code (two `cout` statements before
     the first `cin >> choice`). Enter one choice integer and press Enter.
4. Unexpected starting level on second run of NRZI / AMI / Diff Manchester:
   - Because `v`, `ami`, and `diff` persist across loop iterations, restart the
     executable (`.\LineCoding.exe`) when switching or re-testing stateful codes.
5. Program exits immediately after entering choice:
   - Entering a non-numeric value or a number outside 1-6 triggers `return 1`.
================================================================================
*/
