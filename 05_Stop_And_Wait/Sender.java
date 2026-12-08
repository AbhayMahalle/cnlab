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

        System.out.print("Frame to lose (0 for none): ");
        int lost = sc.nextInt();

        int seq = 0;

        for (int i = 1; i <= n; i++) {
            while (true) {

                System.out.println("Sending frame " + i
                                   + " (seq " + seq + ")");

                // Simulate frame loss only once
                if (i == lost) {
                    System.out.println("Frame lost!");
                    lost = 0;
                }
                else {
                    byte[] data = ("DATA " + seq).getBytes();
                    s.send(new DatagramPacket(
                        data, data.length, ip, port));
                }

                // Wait for acknowledgement
                try {
                    DatagramPacket p =
                        new DatagramPacket(new byte[100], 100);

                    s.receive(p);

                    String ack = new String(
                        p.getData(), 0, p.getLength());

                    if (ack.equals("ACK " + seq)) {
                        System.out.println("ACK received: " + seq);
                        seq = 1 - seq;
                        break;
                    }
                }
                catch (SocketTimeoutException e) {
                    System.out.println("Timeout! Resending frame " + i);
                }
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
- Experiment No. & Name : Experiment 05 - One-Bit Sliding Window ARQ
                          (Stop-and-Wait ARQ)
- Aim                   : Simulate One-Bit ARQ of Sliding Window Protocol in
                          peer-to-peer mode and analyze captured packets using
                          Wireshark.
- Purpose of Program    : Demonstrates reliable frame delivery over an unreliable
                          UDP transport using alternating 1-bit sequence numbers
                          (0 and 1), 2-second timeout, retransmission, and
                          duplicate detection.
- Role of Current File  : Sender (Sender.java) - transmits numbered frames
                          ("DATA 0" / "DATA 1"), simulates single frame loss,
                          waits for matching ACKs, retransmits on timeout, and
                          sends "END" when finished.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Stop-and-Wait ARQ (1-Bit Sliding Window):
   - Sender Window Size = 1, Receiver Window Size = 1.
   - Sequence numbers use 1 bit (0 and 1, alternating modulo 2).
   - Sender sends 1 frame, starts a timer, and waits for an ACK before sending
     the next frame.
2. Relevant OSI Layer: Layer 2 (Data Link Layer protocol concept), simulated
   here using Layer 4 UDP (`DatagramSocket`) packets over IP.
3. Why 1-Bit Sequence Number Is Needed:
   - Without sequence numbers, if an ACK is lost, the sender retransmits the
     frame and the receiver cannot tell if it is a new frame or a duplicate!
   - Alternating 0 and 1 lets the receiver discard duplicate frames while still
     re-sending the ACK.
4. Important Formulas:
   - Bandwidth-Delay Product / Link Utilization:
     Efficiency = 1 / (1 + 2 * a), where a = Propagation Time (Tp) /
     Transmission Time (Tt).
   - Throughput drops sharply on high-latency (large `a`) links because the
     sender sits idle waiting for each ACK.
5. Comparison (Stop-and-Wait vs Go-Back-N vs Selective Repeat):
   - Stop-and-Wait: Window = 1, simplest, lowest efficiency on long links.
   - Go-Back-N: Sender window = 2^m - 1, Receiver window = 1, cumulative ACK,
     retransmits from base on timeout.
   - Selective Repeat: Sender window = Receiver window = 2^(m-1), individual
     ACKs, out-of-order buffering, retransmits only lost frame.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Initialization (`Sender.java`):
   - Creates `DatagramSocket s` and sets `s.setSoTimeout(2000)` (2000 ms = 2 sec
     ACK wait timer).
   - Reads interactively via `Scanner`: Receiver IP (`ip`), `port`, total
     frames (`n`), and frame number to simulate losing once (`lost`, `0` = none).
   - Initializes `seq = 0`.
2. Frame Transmission Loop (`for int i = 1; i <= n; i++`):
   - Enters `while (true)` to keep trying frame `i` until acknowledged.
   - Simulated Loss: `if (i == lost)` prints `"Frame lost!"`, resets `lost = 0`
     (so loss occurs only ONCE), and skips `s.send(...)`.
   - Normal Send: Sends UDP datagram `"DATA " + seq` to `(ip, port)`.
3. ACK Reception & Timeout:
   - Waits on `s.receive(p)` (up to 2 seconds).
   - If `"ACK " + seq` arrives -> prints `"ACK received: " + seq`, flips
     `seq = 1 - seq` (0 <-> 1), and `break`s to move to frame `i + 1`.
   - If 2 seconds pass without matching ACK -> `SocketTimeoutException` is
     caught, prints `"Timeout! Resending frame " + i`, and repeats `while(true)`.
4. Termination:
   - After all `n` frames are ACKed, sends `"END"` datagram and closes socket.
5. Hinglish Memory Tricks:
   - "Send karo -> 2s wait karo -> sahi ACK mile to `seq = 1 - seq` karke aage
     badho; timeout ho to wahi frame dubara bhejo!"
   - "Receiver ke paas duplicate aaye to discard karo, par ACK dubara bhejo!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Uses interactive `Scanner` prompts (NOT command-line arguments). Entering
     `0` disables simulated loss (not `-1`).
   - If an unexpected/old ACK arrives before timeout, `if (ack.equals("ACK " + seq))`
     is false and the `while(true)` loop immediately resends the frame instead
     of continuing to wait for the remaining timeout.
   - If the final `"END"` UDP packet is lost on a real lossy link, `Receiver` has
     no timeout and keeps waiting until manually stopped (`Ctrl + C`).

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites:
   - Java JDK (`javac` and `java`).
2. Open Two Terminals in `05_Stop_And_Wait`:
   - In VS Code, open `05_Stop_And_Wait`, then open Terminal 1 and split/open
     Terminal 2 (`Ctrl + Shift + 5`) in the SAME folder.
3. Compile Once (in either terminal):
   javac Sender.java Receiver.java
4. Start Receiver FIRST in Terminal 1:
   java Receiver
   (Then enter Port `5505` and ACK of frame to lose `0` when prompted.)
5. Start Sender SECOND in Terminal 2 (same PC using localhost `127.0.0.1`):
   java Sender
   (Then enter Receiver IP `127.0.0.1`, Port `5505`, Total frames `6`,
    Frame to lose `2` when prompted.)
6. How to Stop:
   - Both programs exit automatically once `"END"` is received.
   - If Receiver keeps waiting (e.g., if Sender aborted early), press `Ctrl + C`.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Terminal 1 (`java Receiver`) Interactive Inputs (in exact order):
1. Port: 5505
   Meaning: UDP port Receiver listens on (must match Sender's Port).
2. ACK of frame to lose (0 for none): 0
   Meaning: Set `0` for no simulated ACK loss, or e.g. `3` to simulate losing
   the ACK of the 3rd accepted frame once.

Terminal 2 (`java Sender`) Interactive Inputs (in exact order):
1. Receiver IP: 127.0.0.1
   Meaning: Both Sender and Receiver run on the same PC (localhost).
2. Port: 5505
   Meaning: Destination UDP port matching Receiver (`5505`).
3. Total frames: 6
   Meaning: Number of frames (1 to 6) to transmit reliably.
4. Frame to lose (0 for none): 2
   Meaning: Frame 2 is intentionally skipped on its first transmission (`0` for
   no simulated frame loss).

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
Case 1: Normal + Frame 2 Lost (Sender `lost=2`, Receiver `lostAck=0`):
--- Terminal 2 (Sender) ---
Receiver IP: 127.0.0.1
Port: 5505
Total frames: 6
Frame to lose (0 for none): 2
Sending frame 1 (seq 0)
ACK received: 0
Sending frame 2 (seq 1)
Frame lost!
Timeout! Resending frame 2
Sending frame 2 (seq 1)
ACK received: 1
Sending frame 3 (seq 0)
ACK received: 0
Sending frame 4 (seq 1)
ACK received: 1
Sending frame 5 (seq 0)
ACK received: 0
Sending frame 6 (seq 1)
ACK received: 1

--- Terminal 1 (Receiver) ---
Port: 5505
ACK of frame to lose (0 for none): 0
Waiting for frames...
Frame 1 accepted (seq 0)
ACK sent: 0
Frame 2 accepted (seq 1)
ACK sent: 1
Frame 3 accepted (seq 0)
ACK sent: 0
Frame 4 accepted (seq 1)
ACK sent: 1
Frame 5 accepted (seq 0)
ACK sent: 0
Frame 6 accepted (seq 1)
ACK sent: 1

Case 2: If Receiver `lostAck=3` (ACK loss):
- Receiver accepts Frame 3 (`seq 0`), prints `ACK lost!`, does not send ACK.
- Sender times out after 2s (`Timeout! Resending frame 3`) and resends `DATA 0`.
- Receiver sees `seq 0 != expected 1`, prints `Duplicate frame discarded`, and
  re-sends `ACK 0`. Sender advances to frame 4!

How to Verify Success:
- Receiver accepts Frames 1 through 6 in order with alternating `seq 0` and `1`,
  and both programs exit cleanly after Sender finishes.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface Selection:
   - Windows: `Adapter for loopback traffic capture` (Npcap Loopback).
   - Linux/Ubuntu: `lo` (Loopback).
   - Two LAN PCs: Active Wi-Fi/Ethernet adapter (use Receiver's LAN IP).
2. Capture Timing:
   - Start Wireshark capture AFTER starting `java Receiver` (or before) and
     BEFORE entering inputs in `java Sender`.
3. Display Filter:
   - `udp.port == 5505`
4. Packets & Fields to Observe:
   - UDP Data packets containing payload `"DATA 0"` or `"DATA 1"` (6 bytes)
     from Sender's ephemeral port -> port `5505`.
   - UDP ACK packets containing payload `"ACK 0"` or `"ACK 1"` (5 bytes) from
     port `5505` -> Sender's ephemeral port.
   - Final `"END"` packet (3 bytes) at completion.
5. Simulated vs Actual Packet Loss:
   - Notice for `lost = 2`, the first `"DATA 1"` is NOT sent onto the wire by
     Sender (`if (i == lost)` skips `s.send`), followed by a ~2.0 second gap in
     Wireshark timestamps before the retransmitted `"DATA 1"` appears.
   - For `lostAck = 3`, you see `"DATA 0"` sent twice ~2s apart (because the
     first `"ACK 0"` was skipped by Receiver) and then `"ACK 0"` sent on retry.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. What is the window size of Stop-and-Wait ARQ?
A1. Sender window size = 1, Receiver window size = 1.
Q2. Why are sequence numbers 0 and 1 sufficient in Stop-and-Wait ARQ?
A2. Because at most one unacknowledged frame is in flight; 1 bit distinguishes
    the current frame from the immediately preceding retransmitted frame.
Q3. What happens when an ACK is lost in Stop-and-Wait ARQ?
A3. Sender times out, retransmits the frame; Receiver detects the duplicate
    sequence number, discards the duplicate data, and re-sends the ACK.
Q4. Which transport protocol does this simulation use underneath?
A4. UDP (`DatagramSocket` and `DatagramPacket`) so that reliability/ARQ logic
    can be demonstrated explicitly at the application level.
Q5. Why do we set `s.setSoTimeout(2000)` on Sender?
A5. To implement the ARQ retransmission timer (2000 ms = 2 seconds); if no ACK
    arrives within 2s, `SocketTimeoutException` triggers retransmission.
Q6. When does Stop-and-Wait ARQ perform poorly?
A6. On links with high Bandwidth-Delay Product (high propagation delay or high
    bandwidth), since the sender waits idle for one full RTT per frame.
Q7. What does `ACK 0` mean in this program?
A7. Positive acknowledgement confirming receipt of the frame with `seq = 0`.
Q8. What is the formula for Stop-and-Wait efficiency?
A8. `eta = 1 / (1 + 2a)` where `a = Tp / Tt` (assuming error-free channel).
Q9. Why is UDP used instead of TCP for simulating ARQ experiments?
A9. TCP already hides retransmissions and sliding windows inside the OS kernel;
    UDP lets our Java code directly control sequence numbers, timeouts, and loss.
Q10. What happens if `lost = 2` is entered on Sender?
A10. Frame 2 is skipped on its first send, Sender times out after 2s, resends
     Frame 2 (`DATA 1`), receives `ACK 1`, and continues normally.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`:
   - Another Receiver is still running on port `5505`. Close old terminal or
     pick another port (e.g., `5506`) on BOTH Sender and Receiver.
2. Sender keeps timing out (`Timeout! Resending frame 1` forever):
   - Receiver was not started first, or Receiver and Sender used different
     ports, or wrong Receiver IP was entered.
3. `java Receiver 5505 6` throws no error but ignores arguments / waits on `Port:`:
   - This program uses interactive `Scanner` prompts, NOT CLI arguments. Just
     run `java Receiver` and `java Sender` and type inputs at the prompts.
4. Entering `-1` for `Frame to lose` keeps running or behaves unexpectedly:
   - Use `0` for no loss (`0 for none`), not `-1`.
5. No packets visible in Wireshark:
   - Select Loopback (`Npcap Loopback` / `lo`) for `127.0.0.1` and ensure filter
     `udp.port == 5505` matches the port you entered.
================================================================================
*/
