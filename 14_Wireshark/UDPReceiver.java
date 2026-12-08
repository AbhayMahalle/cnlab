import java.net.*;
import java.nio.charset.StandardCharsets;

// UDP has datagrams, not a connection handshake. One message per run.
public class UDPReceiver {
    public static void main(String[] args) throws Exception {
        try (DatagramSocket s = new DatagramSocket(Integer.parseInt(args[0]))) {
            System.out.println("Waiting for UDP...");
            byte[] b = new byte[4096]; DatagramPacket p = new DatagramPacket(b,b.length);
            s.receive(p);
            System.out.println(new String(b,0,p.getLength(),StandardCharsets.UTF_8));
        }
    }
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 14 - Packet Format Analysis using Wireshark
                          (also used as UDP transport demo for Exp 03 & Exp 04)
- Aim                   : Generate UDP traffic in peer-to-peer mode and analyze
                          Ethernet II, IPv4, and UDP packet formats in Wireshark.
- Purpose of Program    : Binds a UDP port, waits for a single UDP datagram (up
                          to 4096 bytes), prints its UTF-8 text payload, and
                          exits.
- Role of Current File  : UDP Receiver (UDPReceiver.java) - passive UDP listener
                          paired with `UDPSender.java`.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. UDP Datagram Format (RFC 768):
   - Total UDP Header = Fixed 8 bytes:
     - Source Port (2 B)
     - Destination Port (2 B)
     - Length (2 B) = 8 + payload bytes
     - Checksum (2 B)
   - Followed immediately by UDP payload bytes.
2. Relevant OSI Layer: Layer 4 (UDP, IP Protocol `17`) over Layer 3 (IPv4) and
   Layer 2 (Ethernet II).
3. Why UDP Is Also Used for Exp 03 (Hamming) & Exp 04 (CRC) Wireshark Demo:
   - The C++ Hamming/CRC programs run locally without sockets; `UDPReceiver` +
     `UDPSender` let you transmit the generated codeword in a real UDP packet
     so Wireshark can capture it!

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. `DatagramSocket s = new DatagramSocket(Integer.parseInt(args[0]))`:
   - Binds UDP port `args[0]` (e.g., `5516`, or `5503`/`5504` for Hamming/CRC).
2. Prints `"Waiting for UDP..."` and allocates 4096-byte buffer `byte[] b`.
3. `s.receive(p)` blocks until one UDP datagram arrives.
4. Decodes exact `p.getLength()` bytes as UTF-8 and prints it, then closes.
5. Hinglish Memory Tricks:
   - "UDP mein koi handshake nahi! Seedha 1 packet aata hai (8-byte header +
     data), `p.getLength()` se exact payload print karo!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Requires 1 CLI arg (`<port>`); no `args.length` validation.
   - Payloads > 4096 bytes are truncated by `DatagramSocket.receive`.
   - Receives only ONE datagram and exits.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`) + Wireshark.
2. Compile Once in `14_Wireshark`:
   javac TCPServer.java TCPClient.java UDPReceiver.java UDPSender.java
3. Start Wireshark capture first.
4. Terminal 1 (`UDPReceiver` FIRST):
   java UDPReceiver 5516
   (Use port `5503` for Exp 03 Hamming demo, or `5504` for Exp 04 CRC demo.)
5. Terminal 2 (`UDPSender` SECOND, localhost `127.0.0.1`):
   java UDPSender 127.0.0.1 5516 "Hello UDP"
6. How to Stop: Exits automatically after receiving 1 datagram; else `Ctrl + C`.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Argument (Terminal 1 - UDPReceiver):
1. args[0] = `5516` (or `5503` for Hamming, `5504` for CRC)
   Meaning: UDP port `UDPReceiver` listens on.

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 1 (UDPReceiver) ---
Waiting for UDP...
Hello UDP

--- Terminal 2 (UDPSender) ---
(No console output; exits with code 0.)

How to Verify Success:
- `UDPReceiver` prints `Hello UDP` and Wireshark shows 1 UDP packet on port
  `5516` with `Length = 17` (`8` header + `9` payload bytes).

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Display Filter: `udp.port == 5516` (or `5503` / `5504` for Exp 03/04).
3. Observe:
   - Single UDP packet (NO `SYN`, NO `ACK`, NO `FIN`).
   - IPv4 Header: Protocol = `17 (UDP)`, Total Length = `20 + 8 + payload`.
   - UDP Header (8 B): Src Port, Dst Port `5516`, Length = `8 + payload`,
     Checksum.
   - Data pane: `"Hello UDP"` (or Hamming/CRC codeword).

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. How many bytes is a UDP header?
A1. Fixed 8 bytes (Source Port, Destination Port, Length, Checksum).
Q2. Why do we pass `p.getLength()` to `new String(b, 0, p.getLength(), ...)`?
A2. Because `b` is 4096 bytes long, while the actual datagram may be only 9
    bytes; passing `p.getLength()` avoids printing trailing zero bytes!
Q3. What does `UDP Length` field measure?
A3. Total length of the UDP header (8 bytes) PLUS the UDP payload bytes.
Q4. Why does Wireshark show NO handshake or ACK packets for `UDPReceiver`?
A4. UDP is connectionless and unreliable; it sends datagrams directly without
    establishing or tearing down a connection.
Q5. What happens if `UDPSender` runs BEFORE `UDPReceiver`?
A5. The UDP packet is sent, OS returns ICMP "Port Unreachable" (Type 3, Code 3),
    and the message is lost!
Q6. What IPv4 protocol number represents UDP?
A6. `17`.
Q7. What encoding is used to convert bytes back to text?
A7. `StandardCharsets.UTF_8`.
Q8. When is UDP preferred over TCP?
A8. DNS lookups, VoIP, live video streaming, online gaming, DHCP, SNMP — where
    low latency matters more than retransmitting old packets.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`: Port `5516` busy; use another port.
2. `UDPReceiver` stays waiting forever: `UDPSender` wasn't started or sent to
   wrong port/IP (check ICMP Port Unreachable in Wireshark!).
3. `ArrayIndexOutOfBoundsException`: Forgot `<port>` arg (`java UDPReceiver 5516`).
4. No packets in Wireshark: Capture on Loopback with `udp.port == 5516`.
================================================================================
*/
