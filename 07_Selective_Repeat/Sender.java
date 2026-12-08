import java.net.*;
import java.util.*;

public class Sender {
    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);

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

        if (m < 1 || m > 15 || n < 1 || lost < 0 || lost > n)
            return;

        DatagramSocket s = new DatagramSocket();
        s.connect(ip, port);
        s.setSoTimeout(100);

        int mod = 1 << m;
        int window = mod / 2;
        int base = 1;

        boolean[] acked = new boolean[n+1];
        long[] time = new long[n+1];

        System.out.println("Window size: " + window);

        while (base <= n) {

            // Send new frames or timed-out frames
            for (int i = base; i <= n && i-base < window; i++) {

                long now = System.currentTimeMillis();

                if (acked[i] || (time[i] != 0 && now-time[i] < 2000))
                    continue;

                if (time[i] != 0)
                    System.out.println("Timeout! Resending frame " + i);
                else
                    System.out.println("Sending frame " + i);

                time[i] = now;

                if (i == lost) {
                    System.out.println("Frame lost!");
                    lost = 0;
                    continue;
                }

                int seq = (i-1) % mod;

                byte[] data = ("DATA " + seq).getBytes();
                s.send(new DatagramPacket(data, data.length));
            }

            // Receive individual ACK
            try {
                DatagramPacket p =
                    new DatagramPacket(new byte[100], 100);

                s.receive(p);

                String msg = new String(
                    p.getData(), 0, p.getLength());

                int ack = Integer.parseInt(msg.substring(4));

                int i = base + (ack - (base-1)%mod + mod)%mod;

                if (i <= n && i-base < window &&
                    time[i] != 0 && !acked[i]) {

                    acked[i] = true;
                    System.out.println("ACK received for frame " + i);
                }

                // Slide window
                while (base <= n && acked[base])
                    base++;
            }
            catch (SocketTimeoutException e) {
                // Check individual frame timers again
            }
        }

        byte[] end = "END".getBytes();
        s.send(new DatagramPacket(end, end.length));

        s.close();
    }
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 07 - Selective Repeat Sliding Window ARQ
- Aim                   : Simulate Selective Repeat Sliding Window Protocol in
                          peer-to-peer mode and observe packet traces using
                          Wireshark.
- Purpose of Program    : Sends up to `window = 2^(m-1)` frames over UDP, tracks
                          per-frame acknowledgement flags (`acked[]`) and per-
                          frame timers (`time[]`), receives individual ACKs, and
                          retransmits ONLY timed-out unacknowledged frames.
- Role of Current File  : Sender (Sender.java) - maintains sliding window
                          `[base .. base + window - 1]`, individual frame
                          2-second timers, selective retransmission, and window
                          sliding on contiguous `acked[base]`.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Selective Repeat (SR) ARQ:
   - Most bandwidth-efficient sliding window ARQ protocol.
   - Receiver buffers valid out-of-order frames and sends an INDIVIDUAL ACK for
     each accepted frame.
   - Sender maintains a timer per unacknowledged frame and retransmits ONLY
     the specific frame(s) whose ACK did not arrive within the timeout.
2. Relevant OSI Layer: Layer 2 (Data Link Layer ARQ), simulated over Layer 4 UDP.
3. Critical Formula (Window Size):
   - Sequence space: `mod = 2^m` (for `m`-bit sequence numbers).
   - Maximum Sender Window Size = Receiver Window Size = `2^(m-1) = mod / 2`.
   - For `m = 3`: `mod = 8`, `window = 4` (sequence numbers `0..7`).
   - Why `2^(m-1)`? If window were larger than half the sequence space (e.g.,
     `5` with `mod = 8`), Receiver's window `[4..0]` could overlap with Sender's
     old window `[0..4]` if ACKs were lost, causing duplicate frames to be
     mistaken for new ones!
4. Comparison (Stop-and-Wait vs GBN vs SR):
   - Stop-and-Wait: `W_s = 1`, `W_r = 1`.
   - Go-Back-N: `W_s = 2^m - 1`, `W_r = 1`, cumulative ACK, resends whole window.
   - Selective Repeat: `W_s = 2^(m-1)`, `W_r = 2^(m-1)`, individual ACK,
     out-of-order buffering, resends ONLY lost frame.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Setup & State Arrays:
   - Reads `ip`, `port`, `n` (total frames), `m` (seq bits `1..15`), `lost`
     (frame to drop once, `0` = none).
   - Opens `DatagramSocket s`, calls `s.connect(ip, port)` and
     `s.setSoTimeout(100)` (short 100 ms poll timeout so individual 2000 ms
     frame timers can be checked frequently!).
   - `mod = 1 << m`, `window = mod / 2`, `base = 1`.
   - `boolean[] acked = new boolean[n + 1]`: tracks which frames are ACKed.
   - `long[] time = new long[n + 1]`: stores last send timestamp (ms) per frame.
2. Selective Send / Retransmit Loop (`for i = base .. min(n, base+window-1)`):
   - Skips `i` if `acked[i]` is true OR if `time[i] != 0 && now - time[i] < 2000`
     (still waiting for its 2s timer).
   - If `time[i] != 0`: prints `"Timeout! Resending frame " + i` (ONLY that
     frame!). Else prints `"Sending frame " + i`.
   - Records `time[i] = now`.
   - If `i == lost`: prints `"Frame lost!"`, sets `lost = 0`, skips sending.
   - Else sends `"DATA " + ((i - 1) % mod)`.
3. Individual ACK Reception & Window Slide:
   - Calls `s.receive(p)` (waits up to 100 ms).
   - Parses `ack` from `"ACK <seq>"` via `msg.substring(4)`.
   - Maps `ack` back to frame index: `i = base + (ack - (base - 1) % mod + mod) % mod`.
   - If `i <= n && i - base < window && time[i] != 0 && !acked[i]`: marks
     `acked[i] = true` and prints `"ACK received for frame " + i`.
   - Slides `base` forward: `while (base <= n && acked[base]) base++;`.
4. Termination:
   - Once `base > n`, sends `"END"` and closes socket.
5. Hinglish Memory Tricks:
   - "SR Window = `2^(m-1) = mod / 2`; har frame ka apna timer (`time[i]`) aur
     apna flag (`acked[i]`)."
   - "Sirf jo frame khoya hai wahi dubara bhejo; `base` tab tak aage nahi
     badhega jab tak `acked[base]` true na ho!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Uses interactive `Scanner` prompts (NOT CLI arguments). `0` = no loss.
   - Assumes ACK format is strictly `"ACK <seq>"` (`msg.substring(4)`).
   - Polling every 100 ms (`setSoTimeout(100)`) means timeout occurs around
     2000-2100 ms rather than exact millisecond precision.
   - If `"END"` is lost over real UDP, Receiver keeps waiting until `Ctrl + C`.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Open Two Terminals in `07_Selective_Repeat`:
   - Terminal 1 and Terminal 2 in the SAME folder.
3. Compile Once:
   javac Sender.java Receiver.java
4. Start Receiver FIRST in Terminal 1:
   java Receiver
   (Inputs: Port `5507`, Sequence number bits `3`, ACK of frame to lose `0`.)
5. Start Sender SECOND in Terminal 2 (localhost `127.0.0.1`):
   java Sender
   (Inputs: Receiver IP `127.0.0.1`, Port `5507`, Total frames `13`, Sequence
    number bits `3`, Frame to lose `2`.)
6. Important: Keep `Sequence number bits` (`m`) identical on both sides!
7. How to Stop: Exits automatically after `"END"`; press `Ctrl + C` if stuck.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Terminal 1 (`java Receiver`) Interactive Inputs (in exact order):
1. Port: 5507
   Meaning: UDP port Receiver listens on.
2. Sequence number bits: 3
   Meaning: `m = 3` (`mod = 8`, Receiver window = `2^(3-1) = 4`).
3. ACK of frame to lose (0 for none): 0
   Meaning: `0` = no ACK drop (or e.g. `4` to drop ACK of frame 4 once).

Terminal 2 (`java Sender`) Interactive Inputs (in exact order):
1. Receiver IP: 127.0.0.1
   Meaning: Same PC (localhost).
2. Port: 5507
   Meaning: Matching UDP port `5507`.
3. Total frames: 13
   Meaning: Transmits 13 frames (`1..13`), wrapping `seq 0..7` then `0..4`.
4. Sequence number bits: 3
   Meaning: Must match Receiver (`m = 3` -> window size = `4`).
5. Frame to lose (0 for none): 2
   Meaning: Frame 2 (`seq 1`) is dropped once; frames 3, 4 are accepted and
   buffered by Receiver (`ACK 2`, `ACK 3`), and ONLY Frame 2 is resent on timeout!

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
Sender (`n=13, m=3, lost=2`) & Receiver (`m=3, lostAck=0`):
--- Terminal 2 (Sender) ---
Window size: 4
Sending frame 1
Sending frame 2
Frame lost!
Sending frame 3
Sending frame 4
ACK received for frame 1
Sending frame 5
ACK received for frame 3
ACK received for frame 4
ACK received for frame 5
Timeout! Resending frame 2
ACK received for frame 2
Sending frame 6
... (sends and ACKs frames 6 through 13)

--- Terminal 1 (Receiver) ---
Waiting for frames...
Frame 1 accepted/buffered
Delivered frame 1
ACK sent: 0
Frame 3 accepted/buffered
ACK sent: 2
Frame 4 accepted/buffered
ACK sent: 3
Frame 5 accepted/buffered
ACK sent: 4
Frame 2 accepted/buffered
Delivered frame 2
Delivered frame 3
Delivered frame 4
Delivered frame 5
ACK sent: 1
... (accepts, delivers, and ACKs frames 6..13)

How to Verify Success:
- `Window size: 4` is printed, frames 3, 4, 5 are buffered & individually
  ACKed while frame 2 is missing, ONLY frame 2 is resent on timeout, and then
  Receiver delivers frames 2, 3, 4, 5 together in order (`Delivered frame 2..5`).

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Capture Timing: Start before running Sender.
3. Display Filter: `udp.port == 5507`
4. Packets & Fields to Observe:
   - `"DATA 0"`, `"DATA 2"`, `"DATA 3"`, `"DATA 4"` sent (`DATA 1` skipped).
   - Individual `"ACK 0"`, `"ACK 2"`, `"ACK 3"`, `"ACK 4"` returned! (Contrast
     with Go-Back-N where Receiver kept repeating `"ACK 0"`!)
   - After 2s timeout, ONLY `"DATA 1"` is retransmitted (not 2, 3, 4), followed
     by `"ACK 1"`, and then `"DATA 5"`, `"DATA 6"`, ...
5. Simulated vs Real Loss:
   - Frame 2's first `"DATA 1"` is absent on the wire because Sender skipped
     `s.send(...)`; only the timed-out retransmission of `"DATA 1"` appears.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. What is the maximum window size in Selective Repeat for `m`-bit sequence
    numbers?
A1. `2^(m-1)` for BOTH Sender and Receiver (half of the sequence space).
Q2. Why must Selective Repeat window size be at most `2^(m-1)`?
A2. To prevent the receiver's expected window from overlapping with sequence
    numbers of unacknowledged old frames if all ACKs are lost.
Q3. How does Selective Repeat handle out-of-order frames at the receiver?
A3. It buffers valid out-of-order frames within `[base .. base + window - 1]`
    and sends individual ACKs for them, delivering them in order once missing
    frames arrive.
Q4. Why does `Sender.java` use `setSoTimeout(100)` when the frame timeout is
    2000 ms?
A4. Java's `DatagramSocket` has only one socket receive timeout; polling every
    100 ms lets the loop wake up frequently to check individual `time[i]`
    timestamps against 2000 ms.
Q5. What happens when Frame 2 arrives after Frames 3, 4, 5 were buffered?
A5. Receiver delivers Frame 2 AND immediately flushes buffered Frames 3, 4, 5
    in contiguous order, sliding `base` from 2 to 6.
Q6. Why is Selective Repeat more efficient than Go-Back-N?
A6. Only the actually lost/timed-out frame is retransmitted instead of the
    entire window of subsequent frames.
Q7. What is the trade-off of Selective Repeat?
A7. Higher memory and complexity: requires out-of-order receive buffers and
    per-frame timers at the sender.
Q8. What does `while (base <= n && acked[base]) base++;` do?
A8. Slides the sender window past all contiguous acknowledged frames starting
    from `base`.
Q9. In `Sender.java`, what does `s.connect(ip, port)` do for a UDP socket?
A9. It does NOT create a handshake; it only binds the default remote IP/port so
    `DatagramPacket(data, data.length)` can omit destination address/port and
    filters incoming packets from other peers.
Q10. Compare `ACK` behavior in GBN vs SR when frame 2 is lost.
A10. GBN Receiver discards frames 3..5 and repeats `ACK 0`; SR Receiver buffers
     frames 3..5 and sends individual `ACK 2`, `ACK 3`, `ACK 4`.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`: Port busy; use another port.
2. Sender exits immediately after prompts: Check `1 <= m <= 15`, `n >= 1`,
   `0 <= lost <= n`.
3. `NumberFormatException` or `StringIndexOutOfBoundsException`: Ensure Receiver
   and Sender ports aren't receiving stray traffic and both use matching `m`.
4. Confusing CLI args with interactive prompts: Run `java Receiver` and
   `java Sender` without args and enter values at prompts (`0` = no loss).
5. No packets in Wireshark: Select Loopback interface and filter `udp.port == 5507`.
================================================================================
*/
