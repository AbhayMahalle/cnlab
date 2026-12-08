import java.net.*;
import java.util.*;

public class Sender {
    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);
        DatagramSocket s = new DatagramSocket();
        s.setSoTimeout(2000);

        System.out.print("Receiver IP: ");
        InetAddress ip = InetAddress.getByName(sc.next());

        System.out.print("Port: ");
        int port = sc.nextInt();

        System.out.print("Total frames: ");
        int n = sc.nextInt();

        System.out.print("Sequence number bits: ");
        int m = sc.nextInt();

        System.out.print("Frame to lose (0 for none): ");
        int lost = sc.nextInt();

        if (m < 1 || m > 15 || n < 1 || lost < 0 || lost > n) {
            s.close();
            return;
        }

        int mod = 1 << m;
        int window = mod - 1;
        int base = 1, next = 1;

        System.out.println("Window size: " + window);

        while (base <= n) {

            // Send all frames allowed by window
            while (next <= n && next - base < window) {

                int seq = (next - 1) % mod;

                System.out.println("Sending frame " + next
                                   + " (seq " + seq + ")");

                if (next == lost) {
                    System.out.println("Frame lost!");
                    lost = 0;
                }
                else {
                    byte[] data = ("DATA " + seq).getBytes();

                    s.send(new DatagramPacket(
                        data, data.length, ip, port));
                }

                next++;
            }

            // Wait for cumulative ACK
            try {
                DatagramPacket p =
                    new DatagramPacket(new byte[100], 100);

                s.receive(p);

                String msg = new String(
                    p.getData(), 0, p.getLength());

                int ack = Integer.parseInt(msg.split(" ")[1]);

                int advance =
                    (ack - (base - 1) % mod + mod) % mod + 1;

                if (advance <= next - base) {
                    base += advance;

                    System.out.println("ACK " + ack +
                        ": frames through " + (base - 1) +
                        " acknowledged");
                }
                else {
                    System.out.println("Duplicate/old ACK ignored: " + ack);
                }
            }
            catch (SocketTimeoutException e) {
                System.out.println("Timeout! Go back to frame " + base);

                next = base;
            }
        }

        byte[] end = "END".getBytes();
        s.send(new DatagramPacket(end, end.length, ip, port));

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
- Purpose of Program    : Transmits up to `window = 2^m - 1` pipelined frames
                          over UDP before waiting for cumulative ACKs; on
                          timeout, goes back to `base` and retransmits all
                          unacknowledged frames in the window.
- Role of Current File  : Sender (Sender.java) - manages `base`, `next`,
                          `window = (1 << m) - 1`, sequence wrap `mod = 2^m`,
                          simulated single frame loss, cumulative ACK parsing,
                          and Go-Back-N retransmission on timeout.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Go-Back-N (GBN) ARQ:
   - Pipelined sliding window protocol where Sender can have multiple
     unacknowledged frames in flight simultaneously.
   - If frame `k` is lost or damaged, Receiver discards `k` and ALL subsequent
     out-of-order frames (`k+1, k+2, ...`); Sender times out and "goes back"
     to frame `k` (`base`), retransmitting `k` and all following frames.
2. Relevant OSI Layer: Layer 2 (Data Link Layer ARQ), simulated via Layer 4
   UDP sockets.
3. Critical Formula (Window Size):
   - Sequence numbers range from `0` to `2^m - 1` (`mod = 2^m`, where `m` =
     sequence number bits).
   - Maximum Sender Window Size: `W_max = 2^m - 1` (e.g., for `m = 3`, `mod = 8`,
     `window = 7`).
   - Receiver Window Size: `1` (accepts strictly in-order frames).
   - Why `2^m - 1` and NOT `2^m`? If `W = 2^m`, Receiver cannot distinguish a
     brand-new window of frames `0..2^m-1` from a complete retransmission when
     all ACKs are lost!
4. Cumulative Acknowledgement:
   - `ACK k` confirms that all frames up through sequence `k` have been
     received correctly in order.
5. Comparison (GBN vs Selective Repeat):
   - GBN: Sender window `2^m - 1`, Receiver window `1`, simple receiver (no
     buffering), wastes bandwidth retransmitting valid frames after a loss.
   - SR: Both windows `2^(m-1)`, Receiver buffers out-of-order frames,
     retransmits only the missing frame, more complex timers/buffers.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Inputs & Validation:
   - Reads `ip`, `port`, `n` (total frames), `m` (sequence bits), `lost` (frame
     to drop once, `0` = none) via `Scanner`.
   - Validates `1 <= m <= 15`, `n >= 1`, `0 <= lost <= n`.
   - Computes `mod = 1 << m` (`2^m`), `window = mod - 1`, `base = 1`, `next = 1`.
   - Sets `s.setSoTimeout(2000)` (2-second timer).
2. Sending Window (`while (next <= n && next - base < window)`):
   - Computes sequence number `seq = (next - 1) % mod` (0-indexed seq for
     1-indexed frame `next`).
   - If `next == lost`: prints `"Frame lost!"`, resets `lost = 0`, skips send.
   - Else sends `"DATA " + seq` over UDP and increments `next`.
3. Cumulative ACK Calculation:
   - Waits on `s.receive(p)` for `"ACK <ack>"`.
   - Calculates `advance = (ack - (base - 1) % mod + mod) % mod + 1`.
   - Checks `if (advance <= next - base)`:
     - True means `ack` is within the active unacked window `[base .. next-1]`,
       so `base += advance` slides the window forward!
     - False means `ack` is an old/duplicate ACK (already below `base`), so it
       prints `"Duplicate/old ACK ignored: " + ack`.
4. Timeout (Go-Back-N Action):
   - On `SocketTimeoutException`: prints `"Timeout! Go back to frame " + base`
     and resets `next = base`, causing the inner `while` loop to resend all
     frames from `base` up to the window limit!
5. Termination:
   - When `base > n`, sends `"END"` and closes socket.
6. Hinglish Memory Tricks:
   - "GBN Window = `2^m - 1`; Receiver window = `1` (out-of-order seedha
     discard)."
   - "Timeout pe `next = base` kar do -> `base` se saare frames dubara bhejo!"
7. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Uses interactive `Scanner` prompts (NOT CLI arguments). Use `0` for no loss.
   - Uses a single `s.setSoTimeout(2000)` on `receive()`: if duplicate ACKs
     arrive, the 2s wait restarts from the last received packet (though once
     in-flight duplicates finish, timeout fires normally).
   - If `"END"` UDP datagram is lost, Receiver waits indefinitely.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites:
   - Java JDK (`javac`, `java`).
2. Open Two Terminals in `06_Go_Back_N`:
   - Terminal 1 and Terminal 2 in the SAME folder.
3. Compile Once:
   javac Sender.java Receiver.java
4. Start Receiver FIRST in Terminal 1:
   java Receiver
   (Enter Port `5506`, Sequence number bits `3`, ACK of frame to lose `0`.)
5. Start Sender SECOND in Terminal 2 (localhost `127.0.0.1`):
   java Sender
   (Enter Receiver IP `127.0.0.1`, Port `5506`, Total frames `13`, Sequence
    number bits `3`, Frame to lose `2`.)
6. Important Rule:
   - Keep `Sequence number bits` (`m`) identical on BOTH Sender and Receiver!
7. How to Stop:
   - Both exit automatically after `"END"`; press `Ctrl + C` if needed.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Terminal 1 (`java Receiver`) Interactive Inputs (in exact order):
1. Port: 5506
   Meaning: UDP port Receiver listens on.
2. Sequence number bits: 3
   Meaning: `m = 3` bits -> sequence numbers wrap `0..7` (`mod = 8`), window = 7.
3. ACK of frame to lose (0 for none): 0
   Meaning: `0` = no simulated ACK loss (or e.g. `4` to drop ACK of frame 4).

Terminal 2 (`java Sender`) Interactive Inputs (in exact order):
1. Receiver IP: 127.0.0.1
   Meaning: Localhost IP for same-PC execution.
2. Port: 5506
   Meaning: Matching UDP port `5506`.
3. Total frames: 13
   Meaning: Sends 13 frames (testing sequence wrap-around past `seq 7` -> `0`).
4. Sequence number bits: 3
   Meaning: Must match Receiver (`m = 3` -> window size = `2^3 - 1 = 7`).
5. Frame to lose (0 for none): 2
   Meaning: Frame 2 (`seq 1`) is dropped once; frames 3..8 are discarded by
   Receiver, then Sender times out and goes back to frame 2 (`Go back to frame 2`).

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
Sender (`n=13, m=3, lost=2`) & Receiver (`m=3, lostAck=0`):
--- Terminal 2 (Sender) ---
Window size: 7
Sending frame 1 (seq 0)
Sending frame 2 (seq 1)
Frame lost!
Sending frame 3 (seq 2)
Sending frame 4 (seq 3)
Sending frame 5 (seq 4)
Sending frame 6 (seq 5)
Sending frame 7 (seq 6)
ACK 0: frames through 1 acknowledged
Sending frame 8 (seq 7)
Duplicate/old ACK ignored: 0
... (duplicate ACK 0s for out-of-order frames 3..8)
Timeout! Go back to frame 2
Sending frame 2 (seq 1)
Sending frame 3 (seq 2)
... (retransmits frames 2 through 8, then slides window through frame 13)

--- Terminal 1 (Receiver) ---
Waiting for frames...
Frame 1 accepted (seq 0)
ACK sent: 0
Out-of-order/duplicate frame discarded: 2
ACK sent: 0
Out-of-order/duplicate frame discarded: 3
ACK sent: 0
... (discards out-of-order seq 2..7 until timeout resends seq 1)
Frame 2 accepted (seq 1)
ACK sent: 1
... (accepts Frame 3 through Frame 13 in order)

How to Verify Success:
- `Window size: 7` appears, Frame 2 is lost once, out-of-order frames 3..8 are
  discarded by Receiver, Sender prints `Timeout! Go back to frame 2` and
  retransmits from frame 2, and Receiver accepts Frames 1..13 in order.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Capture Timing: Start capture before starting Sender.
3. Display Filter: `udp.port == 5506`
4. Packets & Fields to Observe:
   - Burst of up to 7 `"DATA <seq>"` packets sent before waiting for ACKs
     (pipelining!).
   - Observe sequence numbers wrapping `0..7` then back to `0` (`seq 0..7, 0..4`).
   - After `Frame lost!` on `seq 1`, Receiver keeps sending cumulative `"ACK 0"`
     repeatedly for `DATA 2..DATA 7`.
   - After 2-second timeout gap, observe retransmission starting again from
     `"DATA 1"`, `"DATA 2"`, ...
5. Simulated vs Real Loss:
   - Simulated loss suppresses the UDP send in Java, so Wireshark shows the
     missing `"DATA 1"` followed by the Go-Back-N retransmission wave.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. What is the maximum sender window size in Go-Back-N with `m`-bit sequence
    numbers?
A1. `2^m - 1` (e.g., `7` for `m = 3`).
Q2. What is the receiver window size in Go-Back-N?
A2. `1` (the receiver only accepts the single next expected sequence number).
Q3. Why can't Go-Back-N use a sender window of `2^m`?
A3. Because with `W = 2^m`, if all ACKs are lost and the sender retransmits,
    `seq 0` is ambiguous between the old frame 0 and the new wrap-around frame.
Q4. What does a cumulative ACK mean?
A4. `ACK k` confirms all frames up to and including sequence `k` were received
    correctly in order.
Q5. What happens in Go-Back-N when frame 2 is lost but frames 3-8 arrive?
A5. Receiver discards frames 3-8 as out-of-order and keeps re-sending `ACK 0`
    (last in-order seq); Sender times out and retransmits frames 2..8.
Q6. What is the main drawback of Go-Back-N compared to Selective Repeat?
A6. It wastes bandwidth by retransmitting already-received valid frames (`3..8`)
    whenever an earlier frame (`2`) is lost.
Q7. Why does Go-Back-N have higher throughput than Stop-and-Wait?
A7. Pipelining allows up to `2^m - 1` frames in flight per RTT instead of just 1.
Q8. What happens if `m` differs between Sender and Receiver?
A8. Sequence wrap-around (`mod = 2^m`) mismatches, breaking ACK interpretation.
Q9. In `Sender.java`, what does `seq = (next - 1) % mod` compute?
A9. Converts 1-based frame index `next` into 0-based modulo `2^m` sequence
    number.
Q10. How does `Sender.java` ignore old/duplicate ACKs?
A10. It computes `advance` modulo `mod`; if `advance > next - base`, the ACK is
     for an already-acknowledged frame and is ignored.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`:
   - Old Receiver still open; close it or pick a new port on both sides.
2. Sender exits immediately with no output after inputs:
   - Validation failed: ensure `1 <= m <= 15`, `n >= 1`, and `0 <= lost <= n`.
3. Frames stuck / wrong wrap-around:
   - `Sequence number bits` (`m`) must be identical on Sender and Receiver.
4. Confusing interactive prompts with CLI args:
   - Run `java Receiver` and `java Sender` with NO arguments and type inputs
     at prompts (`0` for no loss, not `-1`).
5. No packets in Wireshark:
   - Capture on Loopback (`Npcap Loopback` / `lo`) with filter `udp.port == 5506`.
================================================================================
*/
