import java.net.*;
import java.nio.charset.StandardCharsets;

// Arguments: host port message. Also useful to transmit Hamming/CRC codewords.
public class UDPSender {
    public static void main(String[] args) throws Exception {
        try (DatagramSocket s = new DatagramSocket()) {
            byte[] b = args[2].getBytes(StandardCharsets.UTF_8);
            s.send(new DatagramPacket(b,b.length,InetAddress.getByName(args[0]),Integer.parseInt(args[1])));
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
- Purpose of Program    : Encodes a CLI message string as UTF-8 bytes and sends
                          one UDP datagram to the specified host and port.
- Role of Current File  : UDP Sender (UDPSender.java) - traffic generator paired
                          with `UDPReceiver.java` (also transmits Hamming/CRC
                          codewords for Experiments 03 & 04).

================================================================================
B. IMPORTANT THEORY
================================================================================
1. UDP Connectionless Transmission:
   - `new DatagramSocket()` allocates a local ephemeral UDP port without
     connecting to any peer.
   - `s.send(new DatagramPacket(b, b.length, ip, port))` dispatches a single
     self-contained datagram immediately.
2. Relevant OSI Layer: Layer 4 (UDP, 8-byte header, Protocol `17`).

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. `try (DatagramSocket s = new DatagramSocket())`: opens client UDP socket.
2. `byte[] b = args[2].getBytes(StandardCharsets.UTF_8)`: converts message
   argument to UTF-8 byte array.
3. `s.send(new DatagramPacket(b, b.length, InetAddress.getByName(args[0]), Integer.parseInt(args[1])))`:
   sends one datagram to `(host, port)`.
4. Auto-closes socket and exits.
5. Hinglish Memory Tricks:
   - "`UDPSender` bas ek baar `s.send(DatagramPacket)` karta hai aur exit ho
     jata hai — koi connection setup ya ACK nahi!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Requires 3 CLI args (`host port message`); no `args.length` validation.
   - Because UDP is unreliable, `UDPSender` succeeds even if `UDPReceiver` is
     not running (packet is silently dropped / ICMP unreachable).

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`) + Wireshark.
2. Compile Once in `14_Wireshark`:
   javac TCPServer.java TCPClient.java UDPReceiver.java UDPSender.java
3. Start Wireshark capture first.
4. Terminal 1 (`UDPReceiver` FIRST):
   java UDPReceiver 5516
5. Terminal 2 (`UDPSender` SECOND, localhost `127.0.0.1`):
   java UDPSender 127.0.0.1 5516 "Hello UDP"
   (For Exp 03 Hamming: port `5503` and codeword `"010010100100"`;
    For Exp 04 CRC:     port `5504` and codeword `"111001100110"`.)
6. How to Stop: Exits automatically immediately after sending.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Arguments (Terminal 2 - UDPSender):
1. args[0] = `127.0.0.1`
   Meaning: Receiver IP address (localhost on same PC).
2. args[1] = `5516` (or `5503` for Hamming, `5504` for CRC)
   Meaning: Destination UDP port matching `UDPReceiver`.
3. args[2] = `"Hello UDP"`
   Meaning: Payload text (or codeword) sent in the UDP datagram.

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 2 (UDPSender) ---
(No console output; exits with code 0.)

--- Terminal 1 (UDPReceiver) ---
Waiting for UDP...
Hello UDP

How to Verify Success:
- `UDPReceiver` prints `"Hello UDP"` and Wireshark captures 1 UDP packet on
  port `5516`.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Display Filter: `udp.port == 5516` (or `5503` / `5504`).
3. Observe: 1 UDP datagram (8-byte UDP header + UTF-8 payload); if Receiver was
   NOT running, Wireshark shows an `ICMP Destination unreachable (Port
   unreachable)` reply!

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Does `UDPSender` fail with `Connection refused` if `UDPReceiver` isn't
    running?
A1. No! Because UDP does not connect/handshake, `s.send()` completes normally
    (OS may receive an asynchronous ICMP Port Unreachable).
Q2. What happens if a message contains spaces without quotes?
A2. Only the first word (`args[2]`) is sent; always quote `"Hello UDP"`.
Q3. What is the maximum theoretical UDP payload size in IPv4?
A3. `65535 - 20 (IP) - 8 (UDP) = 65507` bytes (though `UDPReceiver` buffer
    here is `4096` bytes).
Q4. Why do we specify `StandardCharsets.UTF_8`?
A4. Ensures consistent byte encoding across Windows and Linux platforms.
Q5. How does `InetAddress.getByName("127.0.0.1")` work?
A5. Converts the IP string (or resolves hostname) into an `InetAddress` object.
Q6. What are the 4 fields of a UDP header?
A6. Source Port, Destination Port, Length, Checksum (2 bytes each = 8 bytes).
Q7. Why are `TCPClient` and `UDPSender` separate classes here?
A7. So you can compare TCP's handshake/ACK/FIN packets directly against UDP's
    single connectionless datagram in Wireshark.
Q8. Which OSI layer handles IP addresses vs MAC addresses vs Port numbers?
A8. MAC = Layer 2 (Data Link), IP = Layer 3 (Network), Port = Layer 4 (Transport).

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `ArrayIndexOutOfBoundsException`: Pass all 3 args: `<host> <port> "<msg>"`.
2. `UDPReceiver` never prints message: `UDPReceiver` wasn't started before
   `UDPSender`, or port numbers didn't match.
3. No packets in Wireshark: Select Loopback interface and filter `udp.port == 5516`.
================================================================================
*/
