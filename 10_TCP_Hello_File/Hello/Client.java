import java.net.*;
import java.io.*;
import java.util.Scanner;

// TCP client connects, sends a line, reads a reply, then closes.
public class Client {
    public static void main(String[] args) throws Exception {
        try (Socket s = new Socket(args[0],Integer.parseInt(args[1]))) {
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            PrintWriter out = new PrintWriter(s.getOutputStream(),true);
            System.out.print("Message: ");
            out.println(new Scanner(System.in).nextLine());
            System.out.println("Server: " + in.readLine());
        }
    }
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 10A - TCP Berkeley Socket: Say Hello
- Aim                   : Write a TCP client-server program using Java socket
                          primitives to exchange a Hello message and analyze the
                          traffic in Wireshark.
- Purpose of Program    : Connects to a TCP server, sends one text line entered
                          by the user, receives the server's reply line, and
                          closes the connection.
- Role of Current File  : Client (Client.java) - initiates the TCP 3-way
                          handshake to the Server IP and port, sends a message,
                          and displays the server's response.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. TCP (Transmission Control Protocol): Connection-oriented, reliable, ordered,
   full-duplex byte-stream transport protocol (RFC 793 / 9293).
2. Relevant OSI Layer: Layer 4 - Transport Layer.
3. TCP 3-Way Handshake (Connection Establishment):
   - Client -> Server: SYN (seq = x)
   - Server -> Client: SYN-ACK (seq = y, ack = x + 1)
   - Client -> Server: ACK (ack = y + 1)
4. TCP 4-Way Termination: FIN -> ACK -> FIN -> ACK (triggered by `try-with-
   resources` closing the `Socket`).
5. Message Boundaries in TCP:
   - TCP is an unstructured byte stream (no built-in message boundaries).
   - `PrintWriter.println(...)` appends newline (`\n` / `\r\n`), and
     `BufferedReader.readLine()` reads until newline, creating application
     message framing.
6. TCP vs UDP:
   - TCP: Connection-oriented, guaranteed ordered delivery, retransmissions,
     flow/congestion control, 20-60 B header, higher overhead.
   - UDP: Connectionless, best-effort, preserves message boundaries, 8 B header,
     lower latency.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. `Socket s = new Socket(args[0], Integer.parseInt(args[1]))`:
   - Reads server IP/host from `args[0]` and port from `args[1]`.
   - Performs TCP 3-way handshake with `ServerSocket` on `Server.java`.
2. Stream Setup:
   - `in`: `BufferedReader` wrapping `s.getInputStream()` to read text lines.
   - `out`: `PrintWriter(s.getOutputStream(), true)` with `autoFlush = true` so
     `println()` flushes bytes immediately onto the TCP socket!
3. Send & Receive:
   - Prompts `"Message: "`, reads one line from keyboard via `Scanner`, sends
     it with `out.println(...)`.
   - Calls `in.readLine()` (blocks until Server sends a reply line) and prints
     `"Server: " + reply`.
4. Cleanup:
   - `try-with-resources` automatically closes `Socket s` (sending TCP FIN).
5. Hinglish Memory Tricks:
   - "Client: `Socket` banao -> `out.println` se bhejo -> `in.readLine` se reply
     lo -> band!"
   - "`autoFlush = true` zaroori hai, warna message buffer mein hi atka rahega!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - No `args.length` validation: running without `<host> <port>` throws
     `ArrayIndexOutOfBoundsException`.
   - `new Scanner(System.in)` is created inline without closing (harmless for
     single-run exit).
   - Exchanges only ONE message and ONE reply per run.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Open Two Terminals in `10_TCP_Hello_File/Hello`:
   - Terminal 1 and Terminal 2 in the SAME `Hello` subfolder!
3. Compile Once:
   javac Client.java Server.java
4. Start Server FIRST in Terminal 1:
   java Server 5510
5. Start Client SECOND in Terminal 2 (same PC using `127.0.0.1`):
   java Client 127.0.0.1 5510
6. Interaction:
   - In Terminal 2 (Client), type `Hello Server` and press Enter.
   - In Terminal 1 (Server), type `Hello Client` and press Enter.
7. How to Stop:
   - Both programs exit automatically after exchanging one message and reply.
   - Use `Ctrl + C` to abort while waiting.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Arguments (Terminal 2 - Client):
1. args[0] = `127.0.0.1`
   Meaning: Server IP address (`127.0.0.1` = localhost, same PC).
2. args[1] = `5510`
   Meaning: Server TCP listening port (must match `java Server 5510`).

Interactive Keyboard Input:
- Client Terminal (`Message:`): `Hello Server`
  Meaning: Line of text transmitted to the Server.
- Server Terminal (`Reply:`): `Hello Client`
  Meaning: Reply line transmitted back to the Client.

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 1 (Server) ---
Waiting for client...
Client: Hello Server
Reply: Hello Client

--- Terminal 2 (Client) ---
Message: Hello Server
Server: Hello Client

How to Verify Success:
- Server prints `Client: Hello Server`, Client prints `Server: Hello Client`,
  and both exit cleanly with code 0.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Capture Timing: Start capture BEFORE running `java Client 127.0.0.1 5510`.
3. Display Filter: `tcp.port == 5510`
4. Packets & Fields to Observe:
   - Packets 1-3: 3-Way Handshake (`[SYN]`, `[SYN, ACK]`, `[ACK]`).
   - Data Packet 1: `[PSH, ACK]` carrying `"Hello Server\r\n"` (or `\n`),
     followed by TCP `[ACK]`.
   - Data Packet 2: `[PSH, ACK]` carrying `"Hello Client\r\n"` from port
     `5510`, followed by `[ACK]`.
   - Closing Packets: `[FIN, ACK]` and `[ACK]` (connection teardown).
   - Observe TCP Header: Source Port (ephemeral), Dest Port (`5510`), Seq/Ack
     numbers, Window size, Flags (`SYN`, `ACK`, `PSH`, `FIN`).

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. What is the difference between `Socket` and `ServerSocket` in Java?
A1. `ServerSocket` listens passively on a port and waits (`accept()`) for
    incoming connections; `Socket` represents an active connected endpoint.
Q2. Why must `Server` be started before `Client`?
A2. `Client` immediately sends a TCP `SYN` to connect; if no `ServerSocket` is
    listening on that port, the OS rejects it with `Connection refused`.
Q3. What are the 3 steps of the TCP 3-way handshake?
A3. `SYN` (Client -> Server), `SYN-ACK` (Server -> Client), `ACK` (Client ->
    Server).
Q4. Why do we pass `true` to `new PrintWriter(s.getOutputStream(), true)`?
A4. Enables `autoFlush` on `println()`, ensuring the message is transmitted
    immediately rather than sitting in an output buffer.
Q5. Why do we use `BufferedReader.readLine()` and `PrintWriter.println()`?
A5. Because TCP is a raw byte stream without message boundaries; newline acts
    as the message delimiter.
Q6. What is an ephemeral port?
A6. The temporary client-side source port automatically assigned by the OS
    when `new Socket(...)` connects.
Q7. What does TCP `[PSH, ACK]` flag mean in Wireshark?
A7. `PSH` tells the receiver to push buffered data immediately to the
    application; `ACK` acknowledges previously received bytes.
Q8. How does TCP guarantee reliability?
A8. Through sequence numbers, acknowledgements, checksums, and retransmission
    on timeout or duplicate ACKs.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `ConnectException: Connection refused`:
   - Start `java Server 5510` in Terminal 1 BEFORE running `Client`, and ensure
     both use the exact same port (`5510`) and IP (`127.0.0.1`).
2. `ArrayIndexOutOfBoundsException`:
   - Missing CLI arguments! Run `java Client 127.0.0.1 5510` (2 arguments).
3. Client hangs after typing message:
   - Server is waiting for you to type a reply and press Enter in Terminal 1!
4. Wrong folder compilation conflict:
   - Always compile inside `10_TCP_Hello_File/Hello` (do not mix with
     `18_TCP_Chat` which also has `Client`/`Server` classes).
5. No packets in Wireshark:
   - Use Loopback interface (`Npcap Loopback` / `lo`) and filter
     `tcp.port == 5510`.
================================================================================
*/
