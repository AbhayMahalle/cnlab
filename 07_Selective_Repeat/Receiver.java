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

        if (m < 1 || m > 15 || lostAck < 0)
            return;

        DatagramSocket s = new DatagramSocket(port);

        int mod = 1 << m;
        int window = mod / 2;
        int base = 1;

        boolean[] buffer = new boolean[mod];

        System.out.println("Waiting for frames...");

        while (true) {

            DatagramPacket p =
                new DatagramPacket(new byte[100], 100);

            s.receive(p);

            String msg = new String(
                p.getData(), 0, p.getLength());

            if (msg.equals("END"))
                break;

            int seq = Integer.parseInt(msg.substring(5));

            int offset = (seq - (base-1)%mod + mod)%mod;
            int frame = base + offset;

            boolean drop = false;

            // Accept and buffer new frames
            if (offset < window && !buffer[seq]) {

                buffer[seq] = true;

                System.out.println("Frame " + frame + " accepted/buffered");

                if (frame == lostAck) {
                    drop = true;
                    lostAck = 0;
                }

                // Deliver consecutive frames in order
                while (buffer[(base-1)%mod]) {

                    buffer[(base-1)%mod] = false;

                    System.out.println("Delivered frame " + base);

                    base++;
                }
            }
            else {
                System.out.println("Duplicate frame (seq " + seq + ")");
            }

            if (drop) {
                System.out.println("ACK lost!");
                continue;
            }

            // Send individual ACK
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
- Experiment No. & Name : Experiment 07 - Selective Repeat Sliding Window ARQ
- Aim                   : Simulate Selective Repeat Sliding Window Protocol in
                          peer-to-peer mode and observe packet traces using
                          Wireshark.
- Purpose of Program    : Receives frames over UDP within the receiver window
                          `[base .. base + window - 1]`, buffers out-of-order
                          frames, delivers contiguous in-order frames, sends
                          individual ACKs, and simulates optional single ACK loss.
- Role of Current File  : Receiver (Receiver.java) - manages `buffer[mod]` of
                          window size `2^(m-1)`, delivers consecutive frames as
                          gaps fill, and returns individual `"ACK <seq>"`.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Selective Repeat Receiver Principle:
   - Receiver Window Size = `2^(m-1) = mod / 2`.
   - Any incoming frame whose `offset` from `base` is `< window` and not yet
     buffered (`!buffer[seq]`) is accepted and buffered.
   - Contiguous frames starting at `base` are delivered to the upper layer
     while sliding `base` forward.
   - Even if a frame is a duplicate (`offset >= window` or already buffered),
     Receiver still sends its individual `"ACK " + seq` (unless simulated ACK
     loss drops it) so the Sender can slide its window.
2. Relevant OSI Layer: Layer 2 (Data Link Layer ARQ), simulated via Layer 4 UDP.
3. Formula: `mod = 2^m`, `window = 2^(m-1) = mod / 2`.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Inputs & Setup:
   - Reads `port`, `m` (`1..15`), and `lostAck` (`0` = none).
   - Opens `DatagramSocket s = new DatagramSocket(port)`.
   - `mod = 1 << m`, `window = mod / 2`, `base = 1`, `boolean[] buffer = new boolean[mod]`.
2. Receive Loop:
   - Waits for UDP packet; exits if `"END"`.
   - Parses `seq` from `"DATA <seq>"` via `msg.substring(5)`.
   - Computes `offset = (seq - (base - 1) % mod + mod) % mod` and
     `frame = base + offset`.
3. Buffering & In-Order Delivery:
   - `if (offset < window && !buffer[seq])`:
     - Marks `buffer[seq] = true`, prints `"Frame " + frame + " accepted/buffered"`.
     - If `frame == lostAck`: sets `drop = true`, resets `lostAck = 0`.
     - `while (buffer[(base - 1) % mod])`: clears slot, prints
       `"Delivered frame " + base`, increments `base++`.
   - `else`: prints `"Duplicate frame (seq " + seq + ")"`.
4. Individual ACK Transmission:
   - If `drop`: prints `"ACK lost!"` and `continue`s without sending ACK.
   - Else sends `"ACK " + seq` to Sender's IP and port.
5. Hinglish Memory Tricks:
   - "Window ke andar (`offset < window`) koi bhi naya frame aaye -> `buffer[seq] = true`!"
   - "Jab `base` wala frame aa jaye -> `while` loop se saare consecutive buffered
     frames deliver karke `base++` karo!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Uses interactive `Scanner` prompts (NOT CLI arguments); `0` = no loss.
   - Assumes packet payload starts with `"DATA "` (5 chars before `<seq>`).
   - No timeout on Receiver: waits indefinitely if `"END"` is lost or Sender
     aborts (`Ctrl + C` to stop).

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Compile Once in `07_Selective_Repeat`:
   javac Sender.java Receiver.java
3. Terminal 1 (Receiver - start FIRST):
   java Receiver
   (Inputs: Port `5507`, Sequence number bits `3`, ACK of frame to lose `0`.)
4. Terminal 2 (Sender - start SECOND, localhost `127.0.0.1`):
   java Sender
   (Inputs: Receiver IP `127.0.0.1`, Port `5507`, Total frames `13`, Sequence
    number bits `3`, Frame to lose `2`.)
5. How to Stop: Exits automatically on `"END"`; press `Ctrl + C` if needed.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Terminal 1 (`java Receiver`):
1. Port: 5507
   Meaning: UDP port Receiver listens on.
2. Sequence number bits: 3
   Meaning: `m = 3` (`mod = 8`, `window = 4`). Must match Sender.
3. ACK of frame to lose (0 for none): 4
   Meaning: Drops ACK of frame 4 once (`0` for no ACK loss).

Terminal 2 (`java Sender`):
1. Receiver IP: 127.0.0.1
2. Port: 5507
3. Total frames: 13
4. Sequence number bits: 3
5. Frame to lose (0 for none): 0

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
With `m = 3, lostAck = 4` and Sender `n = 13, m = 3, lost = 0`:
Port: 5507
Sequence number bits: 3
ACK of frame to lose (0 for none): 4
Waiting for frames...
Frame 1 accepted/buffered
Delivered frame 1
ACK sent: 0
...
Frame 4 accepted/buffered
Delivered frame 4
ACK lost!
... (frames 5, 6, 7 accepted/delivered)
Duplicate frame (seq 3)
ACK sent: 3
... (continues through Frame 13)

How to Verify Success:
- `Delivered frame 1` through `Delivered frame 13` appear in strict 1..13 order
  even when frames arrived out of order or an ACK was dropped.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Display Filter: `udp.port == 5507`
3. Observe: Individual `"ACK <seq>"` packets for out-of-order buffered frames,
   followed later by retransmission of ONLY the missing/unacked frame.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why does `Receiver` keep a boolean array `buffer[mod]`?
A1. To remember which sequence numbers within the receive window have already
    arrived out-of-order so they can be delivered in sequence once earlier gaps
    close.
Q2. What happens when `frame 4` arrives before `frame 2`?
A2. `frame 4` is marked `buffer[3] = true`, `ACK 3` is sent, and `Delivered`
    waits until `frame 2` (`seq 1`) arrives.
Q3. Why is `offset = (seq - (base - 1) % mod + mod) % mod` used?
A3. It computes the circular distance ahead of `base`'s sequence number; old
    duplicates wrap to values `>= window` and are rejected cleanly!
Q4. Why do we still send `ACK <seq>` for a duplicate frame (`else` branch)?
A4. Because the sender may not have received the original ACK and would keep
    retransmitting that frame without advancing its window.
Q5. What is the Receiver window size when `m = 3`?
A5. `2^(3-1) = 4`.
Q6. What happens if `m = 1`?
A6. `mod = 2`, `window = 1` — Selective Repeat reduces to Stop-and-Wait ARQ.
Q7. Why must `lostAck` be `>= 0`?
A7. `0` means no ACK loss; positive integer `k` drops ACK of frame `k` once.
Q8. What terminates the Receiver?
A8. Receiving the `"END"` datagram from Sender.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`: Port busy; change port on both sides.
2. Receiver exits immediately: `m` outside `1..15` or `lostAck < 0`.
3. `Duplicate frame` loop / stall: `m` does not match Sender's `m`.
4. Receiver hangs after Sender crashed: Press `Ctrl + C` in Terminal 1.
================================================================================
*/
