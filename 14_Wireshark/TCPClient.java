import java.net.*;
import java.io.*;

// Arguments: host port message (quote messages containing spaces).
public class TCPClient {
    public static void main(String[] args) throws Exception {
        try (Socket s = new Socket(args[0],Integer.parseInt(args[1]))) {
            new PrintWriter(s.getOutputStream(),true).println(args[2]);
        }
    }
}
javac TCPClient.java TCPServer.java UDPReceiver.java UDPSender.java 
java TCPServer 5000
java TCPClient localhost 5000 "Hello from TCP Client"


java UDPReceiver 5001
java UDPSender localhost 5001 "Hello from UDP Sender"

/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 14 - Packet Format Analysis using Wireshark
                          (Ethernet, IP, TCP, UDP)
- Aim                   : Generate TCP and UDP traffic in peer-to-peer mode
                          and analyze Ethernet II, IPv4, TCP, and UDP packet
                          headers using Wireshark.
- Purpose of Program    : Connects to `TCPServer` over TCP, transmits one
                          command-line message string, and closes cleanly so
                          Wireshark captures the full TCP packet lifecycle.
- Role of Current File  : TCP Client (TCPClient.java) - traffic generator for
                          TCP packet inspection (paired with `TCPServer.java`).

================================================================================
B. IMPORTANT THEORY
================================================================================
1. TCP Connection Lifecycle:
   - `new Socket(host, port)` triggers `SYN` -> `SYN-ACK` -> `ACK`.
   - `println(args[2])` sends `[PSH, ACK]` with message payload.
   - `try-with-resources` closing `Socket s` triggers `[FIN, ACK]`.
2. Relevant OSI Layer: Layer 4 (TCP) over Layer 3 (IPv4) and Layer 2 (Ethernet II).
3. Header Sizes: Ethernet II = 14 B, IPv4 = 20-60 B (Proto `6`), TCP = 20-60 B.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. `try (Socket s = new Socket(args[0], Integer.parseInt(args[1])))`:
   - Connects to `TCPServer` host `args[0]` and port `args[1]`.
2. `new PrintWriter(s.getOutputStream(), true).println(args[2])`:
   - Sends `args[2]` + newline with `autoFlush = true`.
3. `try` block ends -> closes `Socket s` cleanly (`FIN`).
4. Hinglish Memory Tricks:
   - "Quotes mein message pass karo (`\"Hello TCP\"`) warna spaces ki wajah se
     `args` toot jayenge!"
5. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Requires 3 CLI args (`host port message`); no `args.length` validation.
   - Prints nothing to its own console; `TCPServer` displays the received text.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`) + Wireshark.
2. Compile Once in `14_Wireshark`:
   javac TCPServer.java TCPClient.java UDPReceiver.java UDPSender.java
3. Start Wireshark capture first.
4. Terminal 1 (`TCPServer` FIRST):
   java TCPServer 5515
5. Terminal 2 (`TCPClient` SECOND, localhost `127.0.0.1`):
   java TCPClient 127.0.0.1 5515 "Hello TCP"
6. How to Stop: Exits automatically right after sending.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Arguments (Terminal 2 - TCPClient):
1. args[0] = `127.0.0.1`
   Meaning: Server IP address (same PC).
2. args[1] = `5515`
   Meaning: Matching TCP port of `TCPServer`.
3. args[2] = `"Hello TCP"`
   Meaning: Message string to send (quoted if it contains spaces).

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 2 (TCPClient) ---
(No console output; exits with code 0.)

--- Terminal 1 (TCPServer) ---
Waiting for TCP...
Hello TCP

How to Verify Success:
- `TCPServer` prints `Hello TCP` and Wireshark shows `SYN`, `SYN-ACK`, `ACK`,
  `[PSH, ACK]` with `"Hello TCP"`, and `FIN-ACK` packets on `tcp.port == 5515`.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Display Filter: `tcp.port == 5515`
3. Observe: 3-way handshake, `[PSH, ACK]` payload `"Hello TCP"`, and `[FIN, ACK]`
   teardown across Ethernet/Loopback, IPv4 (`proto=6`), and TCP headers.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why must `"Hello TCP"` be enclosed in double quotes on the command line?
A1. Without quotes, the shell splits `"Hello"` into `args[2]` and `"TCP"` into
    `args[3]`, sending only `"Hello"`.
Q2. What happens if `TCPClient` runs before `TCPServer`?
A2. OS replies with TCP `[RST, ACK]` and Java throws `ConnectException`.
Q3. How many packets at minimum are needed for this single-line TCP exchange?
A3. Typically ~8-10 packets (3 handshake + 1 data + 1 ACK + 3-4 FIN teardown).
Q4. Where is the destination port `5515` stored?
A4. In the 16-bit Destination Port field of the Layer 4 TCP header.
Q5. What is the difference between `PSH` and `URG` TCP flags?
A5. `PSH` asks the receiver to deliver buffered data immediately to the app;
    `URG` marks urgent out-of-band pointer data.
Q6. What IPv4 field prevents packets from looping forever on the network?
A6. `TTL` (Time To Live), decremented by 1 at every router hop.
Q7. Why does `TCPClient` use `println(args[2])`?
A7. `TCPServer` uses `readLine()`, which waits for a newline terminator.
Q8. On two lab PCs, what changes in the command?
A8. Replace `127.0.0.1` with the `TCPServer` machine's LAN IP and capture on
    the active Ethernet/Wi-Fi interface in Wireshark.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `ConnectException: Connection refused`: Start `TCPServer 5515` first.
2. `ArrayIndexOutOfBoundsException`: Pass `<host> <port> "<message>"`.
3. Only `"Hello"` received instead of `"Hello TCP"`: Wrap message in quotes.
4. No packets in Wireshark: Capture on Loopback with `tcp.port == 5515`.
================================================================================
*/
