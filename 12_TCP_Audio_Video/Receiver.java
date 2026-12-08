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


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 12 - TCP Audio and Video File Transfer
                          (12A Audio, 12B Video)
- Aim                   : Write a TCP program using Berkeley socket primitives
                          for Audio file transfer (12A) and Video file transfer
                          (12B), and capture traffic using Wireshark.
- Purpose of Program    : Listens on a TCP port, reads the 8-byte expected media
                          file length, writes exact incoming chunks to disk
                          (`.wav` or `.mp4`), and confirms completion (`1`).
- Role of Current File  : Receiver / Server (Receiver.java) - saves incoming
                          audio/video file bytes from `Sender.java`.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Reliable Binary Stream Reception:
   - Reads 64-bit length via `DataInputStream.readLong()`, then loops
     `while (left > 0)` reading `Math.min(left, 4096)` bytes until all bytes
     are written to `FileOutputStream`.
   - TCP handles segmentation, ordering, and retransmission automatically.
2. Relevant OSI Layer: Layer 4 (TCP) + Application Layer framing.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. `ServerSocket server = new ServerSocket(Integer.parseInt(args[0]))` listens
   for Sender and accepts `Socket s`.
2. Reads `long left = in.readLong()`; validates `left >= 0`.
3. Writes `Math.min(left, 4096)` bytes per iteration to `FileOutputStream(args[1])`,
   throwing `EOFException` if stream ends early (`n == -1`).
4. Writes byte `1` back on `s.getOutputStream()` and prints
   `"File received successfully"`.
5. Hinglish Memory Tricks:
   - "Pehle `readLong()` se size lo, phir `while(left > 0)` mein exact chunks
     write karo, aur `write(1)` bhej ke close karo!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Identical code to `10_TCP_Hello_File/File/Receiver.java`.
   - Receives one file per run and exits; overwrites `args[1]` if present.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Compile Once in `12_TCP_Audio_Video`:
   javac Sender.java Receiver.java
3. 12A Audio:
   - Terminal 1 (Receiver FIRST): `java Receiver 5513 received.wav`
   - Terminal 2 (Sender SECOND):  `java Sender 127.0.0.1 5513 ../samples/sample.wav`
4. 12B Video:
   - Terminal 1 (Receiver FIRST): `java Receiver 5513 received.mp4`
   - Terminal 2 (Sender SECOND):  `java Sender 127.0.0.1 5513 ../samples/sample.mp4`
5. How to Stop: Exits automatically when transfer completes; `Ctrl + C` to abort.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Arguments (Terminal 1 - Receiver):
1. args[0] = `5513`
   Meaning: TCP port Receiver listens on.
2. args[1] = `received.wav` (for 12A) or `received.mp4` (for 12B)
   Meaning: Output file path (use a different path from the source file!).

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 1 (Receiver) ---
Waiting for sender...
File received successfully

--- Terminal 2 (Sender) ---
File sent successfully

How to Verify Success:
- `File received successfully` appears and output file hash matches the source
  `../samples/sample.wav` or `../samples/sample.mp4`.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Display Filter: `tcp.port == 5513`
3. Observe: 3-way handshake, segmented TCP payload stream, Receiver ACKs,
   `0x01` confirmation byte, and `FIN-ACK` closing.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why does `Receiver` wrap `Math.min(left, b.length)` in `in.read`?
A1. Prevents reading past the exact file length `left` advertised by Sender.
Q2. What happens if Sender aborts halfway through sending `sample.mp4`?
A2. `in.read` returns `-1` while `left > 0`, throwing `EOFException("Incomplete file")`.
Q3. Does `Receiver` know the original filename?
A3. No; the protocol sends only the 8-byte length and file bytes—Receiver sets
    its output filename via `args[1]`.
Q4. Why are TCP ACKs visible in Wireshark even though `Receiver.java` only
    writes `1` at the very end?
A4. The OS TCP stack automatically sends TCP-layer ACKs for every received data
    segment; byte `1` is an extra application-level confirmation.
Q5. What is the maximum file size `readLong()` can advertise?
A5. Up to `Long.MAX_VALUE` (~9.22 exabytes).
Q6. Why wait for `Receiver` to print `File received successfully` before opening
    the `.mp4`?
A6. Ensures `FileOutputStream` is flushed and closed so the file header/tail is
    complete.
Q7. What port is used in this example?
A7. `5513` (changeable as long as both sides match).
Q8. What error occurs if you run `Receiver` twice on the same port simultaneously?
A8. `BindException: Address already in use`.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`: Wait for previous Receiver to exit
   or choose another port on both terminals.
2. `ArrayIndexOutOfBoundsException`: Provide both `<port> <outputFile>`.
3. Output file won't play: Make sure `args[1]` has the matching extension
   (`.wav` for audio, `.mp4` for video) and wasn't set to the source path.
================================================================================
*/
