import java.net.*;
import java.io.*;

// TCP handshake, data, ACK and connection closing can be seen in Wireshark.
public class TCPServer {
    public static void main(String[] args) throws Exception {
        try (ServerSocket server = new ServerSocket(Integer.parseInt(args[0]))) {
            System.out.println("Waiting for TCP...");
            try (Socket s = server.accept()) {
                System.out.println(new BufferedReader(new InputStreamReader(s.getInputStream())).readLine());
            }
        }
    }
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 14 - Packet Format Analysis using Wireshark
                          (Ethernet, IP, TCP, UDP)
- Aim                   : Generate TCP and UDP traffic in peer-to-peer mode
                          and analyze Ethernet II, IPv4, TCP, and UDP packet
                          headers using Wireshark.
- Purpose of Program    : Minimal one-shot TCP Server that accepts one connection,
                          prints one received line, and closes so Wireshark
                          captures the complete TCP handshake, PSH/ACK data,
                          and FIN/ACK teardown cleanly.
- Role of Current File  : TCP Server (TCPServer.java) - passive listener for the
                          TCP Wireshark capture part (paired with `TCPClient.java`).

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Encapsulation Stack & Header Sizes:
   - Ethernet II (Layer 2): 14 bytes (6B Dst MAC + 6B Src MAC + 2B EtherType
     `0x0800` for IPv4) + optional 4B FCS (often absent on loopback/NIC capture).
   - IPv4 (Layer 3): 20-60 bytes (IHL*4, Src/Dst IP, TTL, Protocol `6`=TCP or
     `17`=UDP, Header Checksum).
   - TCP (Layer 4): 20-60 bytes (Src/Dst Port, 32-bit Seq, 32-bit Ack, Data
     Offset, Flags SYN/ACK/PSH/FIN/RST, Window, Checksum).
   - UDP (Layer 4): Fixed 8 bytes (Src Port, Dst Port, Length, Checksum).
2. TCP vs UDP Traffic Pattern in Wireshark:
   - TCP produces: 3-way handshake (`SYN`, `SYN-ACK`, `ACK`) -> Data (`PSH, ACK`)
     + `ACK` -> 4-way close (`FIN, ACK`, `ACK`).
   - UDP produces: Single datagram with zero handshake and zero teardown!
3. Loopback Note:
   - Capturing on `lo` / `Npcap Loopback` uses loopback/artificial link-layer
     encapsulation; for true physical Ethernet II MAC headers, run Server &
     Client on two separate LAN PCs and capture on Wi-Fi/Ethernet.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. `ServerSocket server = new ServerSocket(Integer.parseInt(args[0]))`:
   - Binds to TCP port passed in `args[0]` (e.g., `5515`).
2. Prints `"Waiting for TCP..."` and blocks at `server.accept()`.
3. Reads one line via `BufferedReader.readLine()` and prints it to console.
4. `try-with-resources` closes `Socket s` and `ServerSocket server`, sending TCP
   `FIN` on the wire.
5. Hinglish Memory Tricks:
   - "TCP mein Wireshark pe 3 cheezein dikhengi: Handshake (`SYN`), Data
     (`PSH,ACK`), aur Teardown (`FIN,ACK`)!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - No `args.length` check (needs `<port>`).
   - Handles only one message from one client, then exits.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`) + Wireshark.
2. Open Two Terminals in `14_Wireshark`:
   javac TCPServer.java TCPClient.java UDPReceiver.java UDPSender.java
3. TCP Capture Test (Port `5515`):
   - Start Wireshark capture first (see Section G).
   - Terminal 1 (Server FIRST): `java TCPServer 5515`
   - Terminal 2 (Client SECOND): `java TCPClient 127.0.0.1 5515 "Hello TCP"`
4. Optional Classic PCAP Save (for Experiment 17):
   - Stop capture -> File > Save As -> choose "Wireshark/tcpdump/... - pcap"
     (classic `.pcap`, NOT `.pcapng`).
5. How to Stop: Both exit automatically after printing `"Hello TCP"`.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Argument (Terminal 1 - TCPServer):
1. args[0] = `5515`
   Meaning: TCP port `TCPServer` listens on.

Terminal 2 (`TCPClient`):
- `127.0.0.1` (Server IP), `5515` (matching port), `"Hello TCP"` (quoted msg).

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 1 (TCPServer) ---
Waiting for TCP...
Hello TCP

--- Terminal 2 (TCPClient) ---
(Exits silently with code 0.)

How to Verify Success:
- `TCPServer` prints `Hello TCP`, both exit cleanly, and Wireshark shows the
  complete TCP handshake + `"Hello TCP"` payload + `FIN` teardown.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux);
   use Ethernet/Wi-Fi adapter when running across two LAN PCs.
2. Timing: Start Wireshark capture BEFORE running `TCPClient`.
3. Display Filter: `tcp.port == 5515` (also try `eth`, `ip`, `tcp`).
4. Header Fields to Observe:
   - Frame / Loopback / Ethernet II (14B: Src MAC, Dst MAC, Type `0x0800`).
   - IPv4 (20B: Version=4, IHL=5 -> 20B, TTL, Protocol=6, Src/Dst IP).
   - TCP (20-32B: Src/Dst Port, Seq, Ack, Flags `[SYN]`, `[SYN, ACK]`,
     `[PSH, ACK]`, `[FIN, ACK]`, Window Size, Checksum).
   - Data pane: `"Hello TCP\r\n"` (or `\n`).

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. What are the header sizes of Ethernet II, IPv4, TCP, and UDP?
A1. Ethernet II = 14 B (without FCS), IPv4 = 20-60 B, TCP = 20-60 B, UDP = 8 B.
Q2. What IPv4 Protocol numbers identify TCP and UDP?
A2. TCP = `6`, UDP = `17` (ICMP = `1`).
Q3. What EtherType value identifies IPv4 inside an Ethernet II frame?
A3. `0x0800` (`0x0806` = ARP, `0x86dd` = IPv6).
Q4. Why do loopback captures in Wireshark show a 4-byte Null/Loopback header
    instead of a 14-byte Ethernet II header?
A4. Loopback is a virtual OS interface (`127.0.0.1`), not physical Ethernet;
    physical wired/wireless NICs produce real 14-byte Ethernet II headers.
Q5. How do you distinguish TCP connection setup from teardown in Wireshark?
A5. Setup uses `SYN` / `SYN-ACK` / `ACK`; teardown uses `FIN` / `ACK`.
Q6. What is the difference between a Capture Filter and a Display Filter?
A6. Capture filter (BPF, set before capture) discards unwanted packets; Display
    filter (`tcp.port == 5515`, applied anytime) only hides them from view.
Q7. Why is Wireshark's default TCP `Seq = 0` or `1` when real TCP uses random
    32-bit ISNs?
A7. Wireshark enables "Relative sequence numbers" by default for readability
    (toggleable in Preferences > Protocols > TCP).
Q8. What is the purpose of the TCP Window Size field?
A8. Flow control: advertises how many bytes the receiver's buffer can accept.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`: Port `5515` busy; pick another port.
2. `ArrayIndexOutOfBoundsException`: Forgot `<port>` arg (`java TCPServer 5515`).
3. No packets visible in Wireshark: Wrong interface selected (must be Loopback
   for `127.0.0.1`), or wrong filter (`udp.port` instead of `tcp.port`).
4. Saved `.pcapng` cannot be parsed by Experiment 17: Use File > Save As >
   select classic `.pcap` format!
================================================================================
*/
