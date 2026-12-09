import java.net.*;
import java.io.*;
import java.nio.ByteBuffer;

// Write each expected chunk exactly once; ACK duplicates again.
// EOF marker is ACKed, then receiver stays briefly to re-ACK a lost final ACK.
public class Receiver {
    public static void main(String[] args) throws Exception {
        int expected = 0;
        boolean done = false;
        try (DatagramSocket s = new DatagramSocket(Integer.parseInt(args[0]));
             FileOutputStream out = new FileOutputStream(args[1])) {
            System.out.println("Waiting for file...");
            while (true) {
                byte[] b = new byte[1028];
                DatagramPacket p = new DatagramPacket(b,b.length);
                try { s.receive(p); }
                catch (SocketTimeoutException e) { if (done) break; else throw e; }
                if (p.getLength() < 4) continue;
                int seq = ByteBuffer.wrap(b).getInt();
                if (seq == expected && !done) {
                    if (p.getLength() == 4) {
                        out.flush(); done = true; s.setSoTimeout(2500);
                    } else out.write(b,4,p.getLength()-4);
                    expected++;
                }
                if (seq < expected) {
                    byte[] ack = ByteBuffer.allocate(4).putInt(seq).array();
                    s.send(new DatagramPacket(ack,ack.length,p.getAddress(),p.getPort()));
                }
            }
        }
        System.out.println("File received successfully");
    }
}

javac Sender.java Receiver.java
java Receiver 5000 received.mp4
java Sender localhost 5000 sample.mp4

/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 13 - UDP File Transfer (Script, Text,
                          Audio, Video)
- Aim                   : Write a program using UDP Berkeley Sockets to transfer
                          Script (`.sh`), Text (`.txt`), Audio (`.wav`), and
                          Video (`.mp4`) files between two machines, and inspect
                          traffic in Wireshark.
- Purpose of Program    : Receives UDP datagrams (`4-byte seq + data`), writes
                          each expected chunk to disk exactly once, detects EOF
                          from a 4-byte (0-data) packet, and lingers 2.5s to
                          re-ACK if the final ACK is lost.
- Role of Current File  : Receiver (Receiver.java) - reconstructs `.sh`, `.txt`,
                          `.wav`, or `.mp4` reliably from UDP datagrams.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Duplicate Suppression & Graceful Shutdown in UDP Stop-and-Wait:
   - If an ACK is lost, Sender retransmits chunk `k`.
   - Receiver tracks `expected`: only `seq == expected` is written to disk and
     advances `expected++`.
   - Any packet with `seq < expected` (including duplicates AND the final EOF
     packet retransmission) still receives a 4-byte ACK so Sender never stalls!
   - After EOF (`p.getLength() == 4`), Receiver sets `done = true` and
     `s.setSoTimeout(2500)` (TIME_WAIT-like linger) before exiting.
2. Relevant OSI Layer: Layer 4 (UDP) + Application-layer Stop-and-Wait.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Setup:
   - `expected = 0`, `done = false`.
   - Opens `DatagramSocket` on `args[0]` and `FileOutputStream` on `args[1]`.
   - Prints `"Waiting for file..."`.
2. Receive Loop:
   - Allocates `byte[] b = new byte[1028]` (4-byte seq + max 1024-byte data).
   - On `s.receive(p)`: if `SocketTimeoutException` occurs AND `done == true`,
     breaks cleanly (2.5s linger expired).
   - Ignores malformed packets `< 4` bytes.
   - Extracts `int seq = ByteBuffer.wrap(b).getInt()`.
3. Write & EOF Handling:
   - `if (seq == expected && !done)`:
     - If `p.getLength() == 4`: EOF marker! Flushes `out`, sets `done = true`,
       sets `s.setSoTimeout(2500)` (2.5s).
     - Else writes `p.getLength() - 4` bytes starting at offset `4`.
     - Increments `expected++`.
4. Send ACK:
   - `if (seq < expected)`: sends 4-byte `seq` ACK back to `p.getAddress()`,
     `p.getPort()` (covers both newly accepted packets and duplicates!).
5. Hinglish Memory Tricks:
   - "`seq == expected` -> file mein likho aur `expected++`; `seq < expected`
     -> duplicate hai, file mein mat likho par ACK zaroor bhejo!"
   - "4-byte empty packet = EOF -> `done = true` karke 2.5s wait karo taaki
     last ACK khone par bhi re-ACK kar sakein!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Assumes single Sender per run on that port.
   - No `args.length` validation; requires `<port> <outputFile>`.
   - Overwrites `args[1]` if it exists; creates partial file if Sender fails
     mid-transfer.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Compile Once in `13_UDP_File_Transfer`:
   javac Sender.java Receiver.java
3. Run ONE pair at a time (Terminal 1 FIRST, Terminal 2 SECOND):
   - Script: T1 `java Receiver 5514 received.sh`  | T2 `java Sender 127.0.0.1 5514 ../samples/sample.sh`
   - Text:   T1 `java Receiver 5514 received.txt` | T2 `java Sender 127.0.0.1 5514 ../samples/sample.txt`
   - Audio:  T1 `java Receiver 5514 received.wav` | T2 `java Sender 127.0.0.1 5514 ../samples/sample.wav`
   - Video:  T1 `java Receiver 5514 received.mp4` | T2 `java Sender 127.0.0.1 5514 ../samples/sample.mp4`
4. Wait ~2.5s for Receiver to print `File received successfully` and exit before
   reusing port `5514`!
5. How to Stop: Exits automatically 2.5s after EOF; `Ctrl + C` to abort early.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Arguments (Terminal 1 - Receiver):
1. args[0] = `5514`
   Meaning: UDP port Receiver listens on.
2. args[1] = `received.mp4` (or `.sh`, `.txt`, `.wav`)
   Meaning: Destination filename where received bytes are written.

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 1 (Receiver) ---
Waiting for file...
File received successfully

--- Terminal 2 (Sender) ---
File sent successfully

How to Verify Success:
- Receiver exits cleanly ~2.5s after Sender and output file is byte-for-byte
  identical to the source file (`Get-FileHash` / `cmp`).

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Display Filter: `udp.port == 5514`
3. Observe: Data datagrams (`<= 1028 B` payload) alternating with 4-byte ACK
   datagrams, ending with a 4-byte EOF datagram + 4-byte final ACK.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why is the receive buffer `1028` bytes instead of `1024`?
A1. `4` bytes for the `int` sequence number header + `1024` bytes max file
    payload = `1028` bytes.
Q2. Why does Receiver wait 2.5 seconds (`setSoTimeout(2500)`) after EOF?
A2. In case the final EOF ACK was lost; if Sender retransmits EOF within 2.5s,
    Receiver is still alive to re-ACK it (like TCP's `TIME_WAIT` state).
Q3. Why does `out.write(b, 4, p.getLength() - 4)` start at offset `4`?
A3. Bytes `0..3` hold the 4-byte sequence number header; actual file data starts
    at byte index `4`.
Q4. What happens if a duplicate packet (`seq < expected`) arrives?
A4. It is NOT written to disk again (`seq == expected` is false), but `seq <
    expected` is true so Receiver re-sends its 4-byte ACK.
Q5. Why does Receiver initially have no timeout (`0`) before EOF?
A5. So Receiver can stay waiting for Sender to start without timing out early.
Q6. Does `Receiver.java` overwrite existing files?
A6. Yes, `new FileOutputStream(args[1])` overwrites an existing file at that path.
Q7. Why must you wait for Receiver to exit before starting the next test on port `5514`?
A7. Receiver stays bound to port `5514` for 2.5s after EOF; starting another
    Receiver immediately causes `BindException: Address already in use`.
Q8. How does `ByteBuffer.wrap(b).getInt()` decode the sequence number?
A8. Reads the first 4 bytes of `b` in big-endian order as a 32-bit `int`.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`: Wait 2.5s for previous Receiver to
   exit, or use another port (e.g. `5524`).
2. `ArrayIndexOutOfBoundsException`: Pass `<port> <outputFile>`.
3. Receiver waits forever: Sender wasn't started or failed before sending EOF;
   press `Ctrl + C`.
================================================================================
*/
