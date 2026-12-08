import java.net.*;
import java.util.*;

public class Receiver {
    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);

        System.out.print("Port: ");
        int port = sc.nextInt();

        System.out.print("Sequence number bits: ");
        int m = sc.nextInt();

        System.out.print("ACK of frame to lose (0 for none): ");
        int lostAck = sc.nextInt();

        if (m < 1 || m > 15) return;

        DatagramSocket s = new DatagramSocket(port);

        int mod = 1 << m;
        int expected = 0, count = 0;

        System.out.println("Waiting for frames...");

        while (true) {

            DatagramPacket p =
                new DatagramPacket(new byte[100], 100);

            s.receive(p);

            String msg = new String(
                p.getData(), 0, p.getLength());

            if (msg.equals("END"))
                break;

            int seq = Integer.parseInt(msg.split(" ")[1]);

            // Accept only expected frame
            if (seq == expected) {
                count++;

                System.out.println("Frame " + count
                                   + " accepted (seq " + seq + ")");

                expected = (expected + 1) % mod;

                if (count == lostAck) {
                    System.out.println("ACK lost!");
                    lostAck = 0;
                    continue;
                }
            }
            else {
                System.out.println(
                    "Out-of-order/duplicate frame discarded: " + seq);
            }

            // Send cumulative ACK
            int ack = (expected + mod - 1) % mod;

            byte[] data = ("ACK " + ack).getBytes();

            s.send(new DatagramPacket(
                data, data.length, p.getAddress(), p.getPort()));

            System.out.println("ACK sent: " + ack);
        }

        s.close();
    }
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 06 - Go-Back-N Sliding Window ARQ
- Aim                   : Simulate Go-Back-N Sliding Window Protocol in
                          peer-to-peer mode and observe packet traces using
                          Wireshark.
- Purpose of Program    : Receives pipelined frames over UDP, accepts only the
                          next expected sequence number (`expected`), discards
                          out-of-order/duplicate frames, and replies with
                          cumulative ACKs `(expected + mod - 1) % mod`.
- Role of Current File  : Receiver (Receiver.java) - enforces strict in-order
                          reception (window size = 1), optionally drops one
                          ACK to simulate ACK loss, and returns cumulative ACKs.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Go-Back-N Receiver Principle:
   - Receiver Window Size = 1 (no out-of-order buffering).
   - Maintains single variable `expected` (next expected sequence `0..2^m - 1`).
   - If `seq == expected`: accept frame, increment `expected = (expected + 1) % mod`,
     and send cumulative ACK for the newly accepted frame.
   - If `seq != expected`: discard frame immediately and re-send cumulative ACK
     for the LAST in-order frame `(expected - 1 + mod) % mod`.
2. Relevant OSI Layer: Layer 2 (Data Link Layer ARQ), simulated over Layer 4 UDP.
3. Formulas: `mod = 2^m`; Sender max window = `2^m - 1`; Receiver window = `1`.
4. Advantages & Disadvantages:
   - Advantage: Receiver needs zero buffer memory for out-of-order frames.
   - Disadvantage: Discarding valid out-of-order frames forces sender to
     retransmit the whole window after any single frame loss.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Inputs & Setup:
   - Reads `port`, `m` (sequence bits `1..15`), and `lostAck` (`0` = none).
   - Opens `DatagramSocket s = new DatagramSocket(port)`.
   - `mod = 1 << m`, `expected = 0`, `count = 0`.
2. Receive Loop:
   - Reads UDP packet; breaks if `"END"`.
   - Parses `seq` from `"DATA <seq>"`.
3. In-Order vs Out-of-Order Check:
   - `if (seq == expected)`:
     - `count++`, prints `"Frame " + count + " accepted (seq " + seq + ")"`.
     - Advances `expected = (expected + 1) % mod`.
     - If `count == lostAck`: prints `"ACK lost!"`, sets `lostAck = 0`, and
       `continue`s (skips sending ACK once).
   - `else`:
     - Prints `"Out-of-order/duplicate frame discarded: " + seq`.
4. Cumulative ACK Transmission:
   - Computes `ack = (expected + mod - 1) % mod` (last in-order sequence).
   - Sends `"ACK " + ack` to Sender (`p.getAddress()`, `p.getPort()`).
5. Hinglish Memory Tricks:
   - "`seq == expected` ho to hi accept karo; warna seedha discard karke
     pichhla cumulative ACK (`expected - 1`) dubara bhejo!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Uses interactive `Scanner` prompts (NOT CLI arguments); `0` = no loss.
   - Because ACKs are cumulative, if `lostAck = 1` is set on a multi-frame burst,
     Frame 2's ACK (`ACK 1`) automatically acknowledges Frame 1 too (timeout
     only occurs if the lost ACK was for the last frame in flight!).
   - No timeout on Receiver: waits forever if Sender crashes or `"END"` is lost.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Compile Once in `06_Go_Back_N`:
   javac Sender.java Receiver.java
3. Terminal 1 (Receiver - start FIRST):
   java Receiver
   (Inputs: Port `5506`, Sequence number bits `3`, ACK of frame to lose `0`.)
4. Terminal 2 (Sender - start SECOND, localhost `127.0.0.1`):
   java Sender
   (Inputs: Receiver IP `127.0.0.1`, Port `5506`, Total frames `13`, Sequence
    number bits `3`, Frame to lose `2`.)
5. How to Stop:
   - Exits automatically on `"END"`; press `Ctrl + C` to stop manually.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Terminal 1 (`java Receiver`):
1. Port: 5506
   Meaning: UDP port Receiver listens on.
2. Sequence number bits: 3
   Meaning: Sequence numbers `0..7` (`mod = 8`); must match Sender.
3. ACK of frame to lose (0 for none): 0
   Meaning: Set `0` for no ACK drop (or e.g. `13` to drop the final ACK once
   and see retransmission of frame 13).

Terminal 2 (`java Sender`):
1. Receiver IP: 127.0.0.1
2. Port: 5506
3. Total frames: 13
4. Sequence number bits: 3
5. Frame to lose (0 for none): 2

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
With `m = 3, lostAck = 0` and Sender `n = 13, m = 3, lost = 2`:
Port: 5506
Sequence number bits: 3
ACK of frame to lose (0 for none): 0
Waiting for frames...
Frame 1 accepted (seq 0)
ACK sent: 0
Out-of-order/duplicate frame discarded: 2
ACK sent: 0
Out-of-order/duplicate frame discarded: 3
ACK sent: 0
... (out-of-order frames discarded until Sender times out)
Frame 2 accepted (seq 1)
ACK sent: 1
...
Frame 13 accepted (seq 4)
ACK sent: 4

How to Verify Success:
- `Frame 1` through `Frame 13` are accepted strictly in order (`seq 0..7, 0..4`)
  and Receiver exits when Sender sends `"END"`.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Filter: `udp.port == 5506`
3. Observe:
   - `"DATA <seq>"` packets from Sender -> port `5506`.
   - Cumulative `"ACK <ack>"` packets from port `5506` -> Sender.
   - Repeated `"ACK 0"` packets when frames `2..7` arrive out of order after
     frame 2 (`seq 1`) was skipped.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why does Receiver compute `ack = (expected + mod - 1) % mod`?
A1. Because `expected` was already incremented (or is waiting for the missing
    frame), so `expected - 1 (mod 2^m)` is the last frame received in order.
Q2. What happens to frames 3, 4, 5 if frame 2 is lost in Go-Back-N?
A2. Receiver discards frames 3, 4, 5 because `seq != expected` (no buffering).
Q3. Why is `+ mod` added inside `(expected + mod - 1) % mod`?
A3. In Java, `-1 % 8` gives `-1` instead of `7`; adding `mod` keeps the modulo
    result positive!
Q4. What is the Receiver window size in Go-Back-N?
A4. `1`.
Q5. When does `lostAck` actually trigger a timeout?
A5. When the dropped ACK is for the last frame in a window/transmission (or
    all subsequent frames were lost), because otherwise the next frame's
    cumulative ACK covers it!
Q6. What stops the Receiver?
A6. Receiving `"END"` from the Sender.
Q7. What happens if `m` is `0` or `16`?
A7. Receiver validates `1 <= m <= 15` and returns immediately if outside range.
Q8. What if `"DATA 7"` is accepted when `m = 3`?
A8. `expected` wraps from `7` to `(7 + 1) % 8 = 0`.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`: Port busy; pick another port.
2. Receiver exits immediately after entering `lostAck`: `m` must be `1..15` and
   entered cleanly as an integer.
3. `Out-of-order/duplicate` for every frame after `seq 7`: `m` does not match
   Sender's `m`.
4. Receiver hangs forever: Sender not started or `"END"` lost; use `Ctrl + C`.
================================================================================
*/
