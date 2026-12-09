import java.net.*;
import java.io.*;

// TCP receiver reads exactly the advertised size, not a single read call.
// Arguments: port outputFile. Use a DIFFERENT path from the original file.
public class Receiver {
    public static void main(String[] args) throws Exception {
        try (ServerSocket server = new ServerSocket(Integer.parseInt(args[0]))) {
            System.out.println("Waiting for sender...");
            try (Socket s = server.accept()) {
                DataInputStream in = new DataInputStream(s.getInputStream());
                long left = in.readLong();
                if (left < 0) throw new IOException("Invalid file size");
                try (FileOutputStream out = new FileOutputStream(args[1])) {
                    byte[] b = new byte[4096];
                    while (left > 0) {
                        int n = in.read(b,0,(int)Math.min(left,b.length));
                        if (n == -1) throw new EOFException("Incomplete file");
                        out.write(b,0,n); left -= n;
                    }
                }
                s.getOutputStream().write(1);
                System.out.println("File received successfully");
            }
        }
    }
}

javac Sender.java Receiver.java
java Receiver 5000 received.pdf
java Sender localhost 5000 sample.pdf

/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 10B - TCP Berkeley Socket: File Transfer
- Aim                   : Write a TCP client-server program to transfer a file
                          over a wired/wireless network and verify via Wireshark.
- Purpose of Program    : Listens on a TCP port, reads the 8-byte expected file
                          size, writes exact bytes in chunks to disk, and sends
                          back a 1-byte confirmation (`1`).
- Role of Current File  : Receiver / Server (Receiver.java) - accepts Sender
                          connection and reconstructs the transmitted file.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Why TCP `read()` Needs a Loop:
   - A single `in.read(b)` over TCP is NOT guaranteed to fill the entire buffer
     or deliver the entire file at once; TCP delivers segments as they arrive.
   - Hence `while (left > 0)` reads `Math.min(left, b.length)` bytes until all
     `left` bytes are received or `n == -1` (premature EOF).
2. Relevant OSI Layer: Layer 4 (TCP) + Application Layer framing (`writeLong`/`readLong`).
3. Advantages of TCP for File Transfer: Guaranteed ordering, zero bit loss,
   automatic flow control & congestion control.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Listen & Accept:
   - `ServerSocket server = new ServerSocket(Integer.parseInt(args[0]))`.
   - Prints `"Waiting for sender..."`, accepts `Socket s`.
2. Read Size & Validate:
   - `long left = in.readLong()` reads 8-byte file length.
   - `if (left < 0) throw new IOException("Invalid file size")`.
3. Exact Byte Loop:
   - Opens `FileOutputStream(args[1])`.
   - Loops `while (left > 0)`: reads up to `Math.min(left, 4096)` bytes; if
     `n == -1`, throws `EOFException("Incomplete file")`; writes `n` bytes and
     decrements `left -= n`.
4. Confirm & Finish:
   - Writes `1` back to `s.getOutputStream()` and prints
     `"File received successfully"`.
5. Hinglish Memory Tricks:
   - "Pehle `readLong()` se size lo, phir `while(left > 0)` mein `Math.min(left,
     4096)` read karke write karo, end mein `write(1)` bhejo!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - No `args.length` validation (needs `<port> <outputFile>`).
   - Handles only 1 file transfer per run and exits.
   - Overwrites `args[1]` without warning if it already exists.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Compile Once in `10_TCP_Hello_File/File`:
   javac Sender.java Receiver.java
3. Terminal 1 (Receiver - start FIRST):
   java Receiver 5511 received.txt
4. Terminal 2 (Sender - start SECOND, localhost `127.0.0.1`):
   java Sender 127.0.0.1 5511 ../../samples/sample.txt
5. Verify Equality (PowerShell):
   (Get-FileHash ../../samples/sample.txt).Hash -eq (Get-FileHash received.txt).Hash
6. How to Stop: Exits automatically after receiving; `Ctrl + C` to abort.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Arguments (Terminal 1 - Receiver):
1. args[0] = `5511`
   Meaning: TCP port Receiver binds to.
2. args[1] = `received.txt`
   Meaning: Output file path to save the incoming bytes (must differ from
   Sender's source file path).

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 1 (Receiver) ---
Waiting for sender...
File received successfully

--- Terminal 2 (Sender) ---
File sent successfully

How to Verify Success:
- `File received successfully` is printed and `received.txt` matches
  `../../samples/sample.txt` byte-for-byte.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Display Filter: `tcp.port == 5511`
3. Observe: 3-way handshake, TCP data segments from Sender -> `5511`,
   Receiver ACKs, 1-byte `0x01` confirmation, and `FIN-ACK` teardown.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why do we pass `(int) Math.min(left, b.length)` to `in.read(...)`?
A1. Ensures Receiver reads only up to `left` remaining bytes of the file and
    does not over-read beyond the advertised length.
Q2. What happens if Sender disconnects mid-transfer?
A2. `in.read(...)` returns `-1` while `left > 0`, throwing `EOFException("Incomplete file")`.
Q3. Why must `DataInputStream.readLong()` match `DataOutputStream.writeLong()`?
A3. Both use big-endian 64-bit integer format so byte count is interpreted identically.
Q4. Can this program transfer images, `.bin`, or `.wav` files too?
A4. Yes; because it uses raw byte streams (`FileInputStream`/`FileOutputStream`),
    it works for any file type.
Q5. Why does Receiver send `s.getOutputStream().write(1)` at the end?
A5. Application-level confirmation telling Sender the file was completely
    received and flushed to disk.
Q6. What happens if `port` is already in use?
A6. `ServerSocket` throws `BindException: Address already in use`.
Q7. What does `left -= n` do?
A7. Tracks remaining expected bytes until `left == 0`.
Q8. Why start Receiver before Sender?
A8. Server must be listening on port `5511` before Client initiates TCP `SYN`.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`: Change port `5511` on both sides.
2. `ArrayIndexOutOfBoundsException`: Pass `<port> <outputFile>` arguments.
3. `EOFException: Incomplete file`: Sender crashed or was killed mid-transfer.
4. No packets in Wireshark: Capture on Loopback interface with `tcp.port == 5511`.
================================================================================
*/
