import java.net.*;
import java.util.*;

public class Receiver {
    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);

        System.out.print("Port: ");
        int port = sc.nextInt();

        System.out.print("ACK of frame to lose (0 for none): ");
        int lostAck = sc.nextInt();

        DatagramSocket s = new DatagramSocket(port);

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

            // Accept only expected sequence number
            if (seq == expected) {
                count++;

                System.out.println("Frame " + count
                                   + " accepted (seq " + seq + ")");

                expected = 1 - expected;

                // Simulate ACK loss only once
                if (count == lostAck) {
                    System.out.println("ACK lost!");
                    lostAck = 0;
                    continue;
                }
            }
            else {
                System.out.println("Duplicate frame discarded");
            }

            // Send ACK to sender
            byte[] ack = ("ACK " + seq).getBytes();

            s.send(new DatagramPacket(
                ack, ack.length, p.getAddress(), p.getPort()));

            System.out.println("ACK sent: " + seq);
        }

        s.close();
    }
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 05 - One-Bit Sliding Window ARQ
                          (Stop-and-Wait ARQ)
- Aim                   : Simulate One-Bit ARQ of Sliding Window Protocol in
                          peer-to-peer mode and analyze captured packets using
                          Wireshark.
- Purpose of Program    : Receives frames over UDP, accepts only the expected
                          1-bit sequence number (0 or 1), discards duplicates,
                          simulates optional single ACK loss, and sends ACKs.
- Role of Current File  : Receiver (Receiver.java) - listens on a UDP port,
                          tracks `expected` sequence bit, delivers in-order
                          frames, discards duplicates while still re-ACKing.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Stop-and-Wait ARQ (1-Bit Sliding Window):
   - Receiver Window Size = 1 (accepts only `expected` seq 0 or 1).
   - If `seq == expected`: deliver frame, toggle `expected = 1 - expected`, and
     send `ACK <seq>`.
   - If `seq != expected`: it is a duplicate (previous ACK was lost/delayed);
     discard data (do NOT increment `count`), and re-send `ACK <seq>` so the
     sender can advance.
2. Relevant OSI Layer: Layer 2 (Data Link Layer ARQ concept), simulated via
   Layer 4 UDP datagrams.
3. Efficiency Formula: `Efficiency = 1 / (1 + 2a)`, where `a = Tp / Tt`.
4. Stop-and-Wait vs Go-Back-N vs Selective Repeat:
   - Stop-and-Wait: Window = 1, 1-bit seq (0, 1).
   - Go-Back-N: Sender window = 2^m - 1, Receiver window = 1 (discards out-of-
     order frames).
   - Selective Repeat: Both windows = 2^(m-1), Receiver buffers out-of-order
     frames.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Setup:
   - Reads `port` and `lostAck` (`0` = no ACK loss) via `Scanner`.
   - Opens `DatagramSocket s = new DatagramSocket(port)` and initializes
     `expected = 0`, `count = 0`.
2. Receive Loop (`while (true)`):
   - Waits for UDP datagram `p`; extracts `msg`.
   - If `msg.equals("END")` -> `break` and close socket.
   - Parses `seq` from `"DATA <seq>"` via `Integer.parseInt(msg.split(" ")[1])`.
3. Expected vs Duplicate Handling:
   - `if (seq == expected)`:
     - Increments `count` (total unique accepted frames), prints accepted msg,
       flips `expected = 1 - expected`.
     - If `count == lostAck`: prints `"ACK lost!"`, resets `lostAck = 0`, and
       `continue`s (skips sending ACK once so Sender times out and retries).
   - `else` (duplicate frame):
     - Prints `"Duplicate frame discarded"` (does NOT increment `count` or flip
       `expected`), then falls through to re-send `"ACK " + seq`!
4. Send ACK:
   - Sends `"ACK " + seq` back to Sender's IP (`p.getAddress()`) and ephemeral
     port (`p.getPort()`).
5. Hinglish Memory Tricks:
   - "`seq == expected` -> accept karo, `expected` palto (1-expected), ACK
     bhejo."
   - "Duplicate aaya -> data mat lo, par purana ACK dubara bhejo taaki Sender
     ruk na jaye!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Uses interactive `Scanner` prompts (NOT CLI arguments).
   - No `setSoTimeout` on Receiver: if Sender crashes or `"END"` UDP packet is
     lost, Receiver waits indefinitely until `Ctrl + C`.
   - Assumes valid `"DATA <int>"` message format (`msg.split(" ")[1]`).

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites:
   - Java JDK (`javac`, `java`).
2. Open Two Terminals in `05_Stop_And_Wait`:
   - Terminal 1 and Terminal 2 in the SAME folder.
3. Compile Once:
   javac Sender.java Receiver.java
4. Start Receiver FIRST in Terminal 1:
   java Receiver
   (Enter Port `5505`, then ACK of frame to lose `0` or e.g. `3`.)
5. Start Sender SECOND in Terminal 2 (localhost `127.0.0.1`):
   java Sender
   (Enter Receiver IP `127.0.0.1`, Port `5505`, Total frames `6`, Frame to
    lose `2`.)
6. How to Stop:
   - Exits automatically when `"END"` arrives; otherwise press `Ctrl + C`.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Terminal 1 (`java Receiver`):
1. Port: 5505
   Meaning: Local UDP port Receiver binds to.
2. ACK of frame to lose (0 for none): 3
   Meaning: Intentionally drops the ACK for accepted Frame 3 once to simulate
   ACK loss (`0` for no ACK loss).

Terminal 2 (`java Sender`):
1. Receiver IP: 127.0.0.1
   Meaning: Loopback IP when running on the same PC.
2. Port: 5505
   Meaning: Must match Receiver's listening port (`5505`).
3. Total frames: 6
   Meaning: Total frames to send.
4. Frame to lose (0 for none): 0
   Meaning: No frame loss on Sender (so Receiver's ACK loss on Frame 3 can be
   observed clearly, or set `2` to test both).

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
With Sender `lost = 0` and Receiver `lostAck = 3` (6 frames):
--- Terminal 1 (Receiver) ---
Port: 5505
ACK of frame to lose (0 for none): 3
Waiting for frames...
Frame 1 accepted (seq 0)
ACK sent: 0
Frame 2 accepted (seq 1)
ACK sent: 1
Frame 3 accepted (seq 0)
ACK lost!
Duplicate frame discarded
ACK sent: 0
Frame 4 accepted (seq 1)
ACK sent: 1
Frame 5 accepted (seq 0)
ACK sent: 0
Frame 6 accepted (seq 1)
ACK sent: 1

--- Terminal 2 (Sender) ---
(Prints `Timeout! Resending frame 3` after Frame 3's ACK is lost, resends
 `DATA 0`, receives `ACK 0`, and finishes frames 4..6.)

How to Verify Success:
- Exactly 6 unique frames (`Frame 1`..`Frame 6`) are accepted in order and
  Receiver exits cleanly when `"END"` is received.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Timing: Start capture before running Sender.
3. Display Filter: `udp.port == 5505`
4. Observe:
   - `"DATA 0"` / `"DATA 1"` from Sender ephemeral port -> `5505`.
   - `"ACK 0"` / `"ACK 1"` from `5505` -> Sender ephemeral port.
   - `"END"` packet at the end.
5. Simulated vs Real Loss:
   - Simulated ACK loss (`ACK lost!`) means Receiver skips `s.send(ACK)`, so
     no `"ACK 0"` packet appears in Wireshark for 2s until Sender retransmits
     `"DATA 0"`.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why does Receiver re-send ACK when a duplicate frame arrives?
A1. Because the previous ACK may have been lost; without re-ACKing, the Sender
    would keep timing out and retransmitting forever.
Q2. Why shouldn't Receiver deliver a duplicate frame to the upper layer?
A2. To preserve data integrity (no duplicated bytes/records at the receiver).
Q3. How does Receiver detect a duplicate in Stop-and-Wait?
A3. The incoming frame's `seq` does not match `expected` (`seq != expected`).
Q4. Why must Receiver be started before Sender?
A4. Even though UDP has no handshake, Receiver must bind port `5505` before
    Sender transmits `DATA 0`, otherwise the packet is dropped (ICMP Port
    Unreachable).
Q5. What is `expected` initialized to in both programs?
A5. `0` (matching Sender's initial `seq = 0`).
Q6. What happens if `lostAck = 3`?
A6. Receiver accepts Frame 3, updates `expected`, skips sending `ACK 0` once,
    then discards the retransmitted `DATA 0` and sends `ACK 0`.
Q7. What does `p.getAddress()` and `p.getPort()` return on Receiver?
A7. The Sender's IP address and dynamically assigned source UDP port so the ACK
    is routed back to the right process.
Q8. What stops the Receiver loop cleanly?
A8. Receiving the `"END"` control datagram from Sender after all frames complete.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`:
   - Close previous Receiver instance or use a different port on both sides.
2. `NumberFormatException` or `ArrayIndexOutOfBoundsException`:
   - Another program sent unrelated UDP data to port `5505`. Use an unused
     port like `5505` or `5515`.
3. Receiver waits forever on `"Waiting for frames..."`:
   - Sender hasn't been started, wrong IP/port was entered in Sender, or `"END"`
     was never sent. Press `Ctrl + C` to stop Receiver.
4. `javac` error: class/filename mismatch:
   - File must be named `Receiver.java` (`public class Receiver`).
================================================================================
*/
