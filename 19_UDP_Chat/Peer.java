import java.net.*;
import java.util.Scanner;
import java.nio.charset.StandardCharsets;

// Both peers bind different local ports and send/receive concurrently.
// UDP preserves datagram boundaries, but does NOT guarantee delivery.
// Arguments: localPort remoteHost remotePort. Run this class in both terminals.
public class Peer {
    public static void main(String[] args) throws Exception {
        try (DatagramSocket s = new DatagramSocket(Integer.parseInt(args[0]))) {
            s.connect(InetAddress.getByName(args[1]),Integer.parseInt(args[2]));
            Thread receiver = new Thread(() -> {
                try {
                    while (true) {
                        byte[] b = new byte[4096]; DatagramPacket p = new DatagramPacket(b,b.length);
                        s.receive(p);
                        String msg = new String(b,0,p.getLength(),StandardCharsets.UTF_8);
                        if (msg.equals("/quit")) { System.out.println("Peer left"); System.exit(0); }
                        System.out.println("Peer: " + msg);
                    }
                } catch (Exception e) { if (!s.isClosed()) System.out.println(e); }
            });
            receiver.setDaemon(true); receiver.start();
            Scanner sc = new Scanner(System.in);
            System.out.println("Type messages; /quit to exit");
            while (sc.hasNextLine()) {
                String msg = sc.nextLine(); byte[] b = msg.getBytes(StandardCharsets.UTF_8);
                if (b.length > 4096) { System.out.println("Message too long"); continue; }
                s.send(new DatagramPacket(b,b.length));
                if (msg.equals("/quit")) break;
            }
        }
    }
}

javac Peer.java
java Peer 5000 localhost 5001
java Peer 5001 localhost 5000

    

/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 19 - UDP Multithreaded Chat
- Aim                   : Write a program using UDP Berkeley socket primitives
                          for full-duplex multithreaded chat and capture
                          packets using Wireshark.
- Purpose of Program    : Symmetric peer-to-peer UDP chat class: binds a local
                          UDP port, associates a remote IP/port, and runs a
                          background receiver thread + main keyboard sender
                          thread so two instances of `Peer` can chat full-duplex.
- Role of Current File  : Symmetric UDP Peer (Peer.java) - run the SAME class
                          in BOTH Terminal 1 and Terminal 2 with swapped ports!

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Peer-to-Peer Symmetric UDP Architecture:
   - Unlike TCP (`ServerSocket` vs `Socket`), UDP has no listening/connecting
     role distinction. Both sides are identical `DatagramSocket` peers!
   - Terminal 1 binds port `5519` and sends to `5520`; Terminal 2 binds port
     `5520` and sends to `5519`.
2. What `s.connect(ip, remotePort)` Does on a UDP `DatagramSocket`:
   - Does NOT send any network packet or perform a handshake!
   - Simply locks the socket's default remote endpoint so `s.send(p)` doesn't
     need IP/port every time and incoming packets from other hosts/ports are
     filtered out by the OS kernel.
3. Relevant OSI Layer: Layer 4 (UDP, 8-byte header, Protocol `17`).
4. UDP Chat vs TCP Chat:
   - UDP: Same `Peer.java` class for both sides, no handshake, preserves
     datagram boundaries (no `readLine` needed), 4096-byte max check, unreliable
     (if `/quit` packet drops, remote peer keeps waiting).
   - TCP: Separate `Server`/`Client`, 3-way handshake, reliable ordered stream.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Socket Setup:
   - `DatagramSocket s = new DatagramSocket(Integer.parseInt(args[0]))`: binds
     `localPort`.
   - `s.connect(InetAddress.getByName(args[1]), Integer.parseInt(args[2]))`:
     associates `remoteHost` and `remotePort`.
2. Background Receiver Thread (`receiver.setDaemon(true)`):
   - Loops receiving up to 4096-byte datagrams into `byte[] b`.
   - Decodes exact `p.getLength()` bytes in UTF-8.
   - If `msg.equals("/quit")`: prints `"Peer left"` and calls `System.exit(0)`.
   - Otherwise prints `"Peer: " + msg`.
   - In `catch`: only prints exception if `!s.isClosed()`.
3. Main Sender Thread:
   - Reads keyboard lines via `Scanner(System.in)`.
   - Converts to UTF-8 `byte[] b`; if `b.length > 4096`, prints
     `"Message too long"` and skips sending.
   - Sends datagram `s.send(new DatagramPacket(b, b.length))`.
   - Breaks if `msg.equals("/quit")` (closing `s` via try-with-resources).
4. Hinglish Memory Tricks:
   - "Dono terminals mein SAME `Peer.java` chalega — bas ports ulta kar do:
     T1 `(5519 -> 5520)`, T2 `(5520 -> 5519)`!"
   - "UDP `s.connect()` sirf address save karta hai, koi handshake nahi karta!"
5. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Requires 3 CLI args (`localPort remoteHost remotePort`); no `args.length`
     validation.
   - Start BOTH peers before sending messages (if Peer 1 sends before Peer 2
     starts, Peer 2 misses the message and OS may return ICMP Port Unreachable,
     which on a connected `DatagramSocket` can throw `PortUnreachableException`
     on subsequent sends/receives!).
   - If `/quit` UDP packet is lost, the other peer stays open until `/quit` or
     `Ctrl + C` is entered there.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Open Two Terminals in `19_UDP_Chat`:
   javac Peer.java
3. Start Peer 1 in Terminal 1:
   java Peer 5519 127.0.0.1 5520
4. Start Peer 2 in Terminal 2 (same PC via `127.0.0.1`, ports SWAPPED):
   java Peer 5520 127.0.0.1 5519
5. Wait until BOTH terminals print `"Type messages; /quit to exit"` BEFORE
   typing messages!
6. Chatting: Type messages in either terminal in any order and press Enter.
7. How to Stop:
   - Type `/quit` in either terminal (normally closes both; if `/quit` packet
     was lost or Peer 2 wasn't up, press `Ctrl + C` on the remaining peer).

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Terminal 1 (`java Peer 5519 127.0.0.1 5520`):
1. args[0] = `5519`       -> Local UDP port Peer 1 listens on.
2. args[1] = `127.0.0.1`  -> Remote Peer 2 IP (same PC).
3. args[2] = `5520`       -> Remote UDP port Peer 2 listens on.

Terminal 2 (`java Peer 5520 127.0.0.1 5519`):
1. args[0] = `5520`       -> Local UDP port Peer 2 listens on.
2. args[1] = `127.0.0.1`  -> Remote Peer 1 IP (same PC).
3. args[2] = `5519`       -> Remote UDP port Peer 1 listens on.

Interactive Chat Input:
- Peer 1 types: `Hello from 5519`
- Peer 2 types: `Hi back from 5520`
- Either types: `/quit`

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 1 (Port 5519) ---
Type messages; /quit to exit
Hello from 5519
Peer: Hi back from 5520
Peer left

--- Terminal 2 (Port 5520) ---
Type messages; /quit to exit
Peer: Hello from 5519
Hi back from 5520
/quit

How to Verify Success:
- Both terminals send/receive messages concurrently in any order and exit
  cleanly on `/quit` (remote side prints `Peer left`).

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Capture Timing: Start capture before sending chat messages.
3. Display Filter: `udp.port == 5519 || udp.port == 5520`
   (Or simply `udp.port == 5519` since every packet between `5519 <-> 5520`
    has `5519` as either source or destination port!)
4. Observe:
   - NO TCP `SYN`/`ACK`/`FIN` packets — every chat line is a standalone UDP
     datagram (`8`-byte UDP header + UTF-8 message bytes).
   - Port `5519 -> 5520` for Peer 1 messages and `5520 -> 5519` for Peer 2.
   - Final `"/quit"` datagram (`UDP Length = 13` = 8 + 5 bytes).

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why do we run the SAME `Peer.java` class in both terminals instead of
    separate `Server` and `Client` classes?
A1. Because UDP is connectionless and symmetric; each peer acts equally as
    both sender and receiver on its own UDP port.
Q2. Why must Terminal 1 and Terminal 2 swap the port arguments?
A2. Peer 1 listens on `5519` and sends to `5520`, so Peer 2 must listen on
    `5520` and send to `5519` (otherwise Peer 1 sends to itself or nowhere!).
Q3. Does `s.connect(...)` in `Peer.java` establish a TCP-like connection?
A3. No; in UDP it creates zero network traffic and merely sets the default
    remote destination and OS receive filter.
Q4. Why do we run the receiver in a separate daemon thread?
A4. So incoming UDP messages are printed immediately even while the main thread
    is blocked waiting for keyboard input (`sc.nextLine()`).
Q5. What happens if you send a message before starting the second peer?
A5. The message is lost and the OS may report ICMP Port Unreachable (causing
    `PortUnreachableException` on a connected `DatagramSocket`).
Q6. Why is `b.length > 4096` checked before sending?
A6. Matches the receiver's 4096-byte `DatagramPacket` buffer so messages aren't
    silently truncated.
Q7. Why doesn't `Peer.java` need `readLine()` / `println()` like TCP chat?
A7. UDP is message-oriented (preserves datagram boundaries); one `s.send()`
    corresponds directly to one `s.receive()`.
Q8. What happens if the `/quit` UDP packet is dropped on the network?
A8. Because UDP has no guaranteed delivery, the other peer won't receive `/quit`
    and must be stopped manually (`/quit` or `Ctrl + C`).

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`:
   - You tried running BOTH terminals with the same `localPort` (`5519`). Swap
     ports (`5519` in T1, `5520` in T2)!
2. `PortUnreachableException` right after sending:
   - You typed and sent a message BEFORE starting the other `Peer` terminal.
     Start both terminals first before chatting.
3. Messages never arrive on either terminal:
   - Check that `args[2]` (`remotePort`) of T1 matches `args[0]` (`localPort`)
     of T2, and vice versa.
4. `ArrayIndexOutOfBoundsException`: Pass all 3 args: `<localPort> <remoteHost>
   <remotePort>`.
5. No packets in Wireshark: Capture on Loopback with `udp.port == 5519 ||
   udp.port == 5520`.
================================================================================
*/
