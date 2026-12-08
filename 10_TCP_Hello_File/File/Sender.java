import java.net.*;
import java.io.*;

// TCP transfers any file as bytes. Send size first, then file chunks.
// Arguments: host port sourceFile.
public class Sender {
    public static void main(String[] args) throws Exception {
        File file = new File(args[2]);
        try (FileInputStream in = new FileInputStream(file);
             Socket s = new Socket(args[0],Integer.parseInt(args[1]))) {
            DataOutputStream out = new DataOutputStream(s.getOutputStream());
            out.writeLong(file.length());
            byte[] b = new byte[4096];
            int n;
            while ((n = in.read(b)) != -1) out.write(b,0,n);
            out.flush();
            // Receiver confirms that the entire file was written.
            if (s.getInputStream().read() == 1) System.out.println("File sent successfully");
            else System.out.println("Transfer not confirmed");
        }
    }
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 10B - TCP Berkeley Socket: File Transfer
- Aim                   : Write a TCP client-server program to transfer a file
                          over a wired/wireless network and verify via Wireshark.
- Purpose of Program    : Reads any file (text or binary) in 4 KB chunks, sends
                          its 8-byte file size followed by raw bytes over TCP,
                          and waits for a 1-byte completion confirmation from
                          the Receiver.
- Role of Current File  : Sender / Client (Sender.java) - connects to Receiver
                          and streams the source file bytes.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. TCP Binary File Transfer:
   - Because TCP is an unstructured byte stream, sending raw file bytes alone
     doesn't tell the receiver when the file ends unless we either close the
     connection (EOF) or send the file size upfront (`DataOutputStream.writeLong`).
   - Sending `file.length()` upfront allows the receiver to detect premature
     disconnection (`EOFException`) AND send back a confirmation byte (`1`) on
     the same open socket!
2. Relevant OSI Layer: Layer 4 - Transport Layer (TCP) + Application Layer framing.
3. Why `byte[]` Streams Instead of `BufferedReader`/`PrintWriter`?
   - Character streams alter line endings (`\r\n` vs `\n`) and corrupt non-UTF-8
     binary files; `FileInputStream`/`OutputStream` preserve exact bytes.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Open File & Socket:
   - `File file = new File(args[2])` opens source path.
   - `try-with-resources` opens `FileInputStream in` and `Socket s` to
     `(args[0], args[1])`.
2. Send File Length + Chunks:
   - `DataOutputStream out = new DataOutputStream(s.getOutputStream())`.
   - `out.writeLong(file.length())` sends exact 64-bit file size (big-endian).
   - Reads up to 4096 bytes at a time into `byte[] b` (`while ((n = in.read(b)) != -1)`)
     and writes exact `n` bytes (`out.write(b, 0, n)`), then `out.flush()`.
3. Confirmation Check:
   - Calls `s.getInputStream().read()` and checks `== 1`. Prints
     `"File sent successfully"` if confirmed, else `"Transfer not confirmed"`.
4. Hinglish Memory Tricks:
   - "Pehle `writeLong(size)` bhejo, phir `4096` byte chunks bhejo, aur end mein
     Receiver se `1` confirmation read karo!"
5. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Requires exactly 3 CLI args (`host port sourceFile`); missing args throw
     `ArrayIndexOutOfBoundsException`.
   - Does not transmit the filename itself — Receiver chooses its own output
     filename via CLI arg.
   - Never pass the same file path to both Sender and Receiver on one PC!

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Open Two Terminals in `10_TCP_Hello_File/File`:
   - Confirm `../../samples/sample.txt` exists (`ls ../../samples`).
3. Compile Once:
   javac Sender.java Receiver.java
4. Start Receiver FIRST in Terminal 1:
   java Receiver 5511 received.txt
5. Start Sender SECOND in Terminal 2 (localhost `127.0.0.1`):
   java Sender 127.0.0.1 5511 ../../samples/sample.txt
6. Verify Byte-for-Byte Equality:
   - Linux / Git Bash: `cmp ../../samples/sample.txt received.txt` (no output =
     identical).
   - Windows PowerShell:
     `(Get-FileHash ../../samples/sample.txt).Hash -eq (Get-FileHash received.txt).Hash`
     (should print `True`).
7. How to Stop: Both programs exit automatically upon completion.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Arguments (Terminal 2 - Sender):
1. args[0] = `127.0.0.1`
   Meaning: Receiver IP address (localhost for same PC).
2. args[1] = `5511`
   Meaning: Receiver TCP port (must match Receiver's port).
3. args[2] = `../../samples/sample.txt`
   Meaning: Path to source file to send (also works with `empty.txt` or
   `binary_test.bin`).

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 1 (Receiver) ---
Waiting for sender...
File received successfully

--- Terminal 2 (Sender) ---
File sent successfully

How to Verify Success:
- Both terminals print success messages AND file hashes / `cmp` confirm
  `received.txt` is 100% byte-for-byte identical to `sample.txt`.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Capture Timing: Start capture before running `java Sender ...`.
3. Display Filter: `tcp.port == 5511`
4. Observe:
   - 3-way TCP handshake (`SYN`, `SYN-ACK`, `ACK`).
   - First data segment includes the 8-byte `long` file length header + file
     payload bytes.
   - Larger files (e.g., `binary_test.bin`) split across multiple TCP segments
     (observe TCP Seq numbers incrementing by segment payload length, plus
     Receiver `ACK`s).
   - 1-byte `0x01` confirmation packet from port `5511` -> Sender, followed by
     `FIN-ACK` teardown.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why do we send `file.length()` before sending file bytes?
A1. So the Receiver knows exactly how many bytes to read, can detect truncated
    transfers (`EOFException`), and can send a completion confirmation before
    closing the socket.
Q2. Why do we use `out.write(b, 0, n)` instead of `out.write(b)`?
A2. The last read chunk is usually smaller than 4096 bytes; writing the full
    array `b` would append garbage bytes to the file.
Q3. Why use `FileInputStream` instead of `FileReader`?
A3. `FileInputStream` transfers raw bytes cleanly for both text and binary
    files without encoding or newline conversions.
Q4. What is the size of `long` written by `DataOutputStream.writeLong()`?
A4. 8 bytes (64-bit signed integer in big-endian network byte order).
Q5. Why does `Sender` wait for `s.getInputStream().read() == 1`?
A5. It confirms Receiver successfully wrote all bytes to disk, not just that
    the OS TCP send buffer accepted them.
Q6. What happens if `sample.txt` is 0 bytes (`empty.txt`)?
A6. `writeLong(0)` is sent, `while(left > 0)` runs 0 times, empty file is
    created, and Receiver still sends `1` confirmation.
Q7. Why must Receiver's output path differ from Sender's source path on one PC?
A7. Opening the same file with `FileOutputStream` would overwrite/truncate the
    source file while `FileInputStream` is reading it!
Q8. Does TCP require application-level sequence numbers like UDP file transfer?
A8. No; TCP automatically numbers, orders, and retransmits segments in the OS
    kernel.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `FileNotFoundException`: Check relative path `../../samples/sample.txt` from
   inside `10_TCP_Hello_File/File`.
2. `ConnectException: Connection refused`: Start `Receiver` before `Sender` and
   verify matching port `5511`.
3. `ArrayIndexOutOfBoundsException`: Pass all 3 args: `<host> <port> <file>`.
4. Output file corrupted/empty on same PC: You passed the same path as source
   and destination; always use a different output filename like `received.txt`.
================================================================================
*/
