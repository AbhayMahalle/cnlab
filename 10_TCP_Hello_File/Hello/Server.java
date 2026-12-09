import java.net.*;
import java.io.*;
import java.util.Scanner;

// TCP: connection-oriented, reliable byte stream. Server accepts a connection.
// readLine + println provide message boundaries.
public class Server {
    public static void main(String[] args) throws Exception {
        try (ServerSocket server = new ServerSocket(Integer.parseInt(args[0]))) {
            System.out.println("Waiting for client...");
            try (Socket s = server.accept()) {
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                PrintWriter out = new PrintWriter(s.getOutputStream(),true);
                System.out.println("Client: " + in.readLine());
                System.out.print("Reply: ");
                out.println(new Scanner(System.in).nextLine());
            }
        }
    }
}

// javac Client.java Server.java
// java Server 5000
// java Client localhost 5000



/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 10A - TCP Berkeley Socket: Say Hello
- Aim                   : Write a TCP client-server program using Java socket
                          primitives to exchange a Hello message and analyze the
                          traffic in Wireshark.
- Purpose of Program    : Binds a TCP port, accepts one client connection, reads
                          one line from the client, sends one reply line from
                          keyboard input, and closes cleanly.
- Role of Current File  : Server (Server.java) - passive TCP listener using
                          `ServerSocket` and `accept()`.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. TCP Server Lifecycle (Berkeley / Java Sockets):
   - `socket()` + `bind()` + `listen()` -> combined in `new ServerSocket(port)`.
   - `accept()` -> blocks until a client completes the 3-way handshake, then
     returns a dedicated `Socket` for that client.
   - `read()` / `write()` -> `BufferedReader.readLine()` and `PrintWriter.println()`.
   - `close()` -> 4-way TCP teardown (`FIN`/`ACK`).
2. Relevant OSI Layer: Layer 4 - Transport Layer.
3. TCP Handshake: `SYN` -> `SYN-ACK` -> `ACK`.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. `ServerSocket server = new ServerSocket(Integer.parseInt(args[0]))`:
   - Binds to TCP port `args[0]` and listens for incoming connections.
2. `Socket s = server.accept()`:
   - Prints `"Waiting for client..."` and blocks until `Client` connects.
3. Read Client & Reply:
   - Wraps `s.getInputStream()` in `BufferedReader` and `s.getOutputStream()` in
     auto-flushing `PrintWriter`.
   - Reads and prints `"Client: " + in.readLine()`.
   - Prompts `"Reply: "`, reads one line from `System.in`, sends via `out.println`.
4. Cleanup:
   - Nested `try-with-resources` closes both `Socket s` and `ServerSocket server`.
5. Hinglish Memory Tricks:
   - "Server: `ServerSocket` kholo -> `accept()` pe ruko -> `readLine()` se
     suno -> `println()` se jawab do -> band!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - No `args.length` validation (needs `<port>`).
   - Serves only a single client connection for one line and exits.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Compile Once in `10_TCP_Hello_File/Hello`:
   javac Client.java Server.java
3. Terminal 1 (Server - start FIRST):
   java Server 5510
4. Terminal 2 (Client - start SECOND, localhost `127.0.0.1`):
   java Client 127.0.0.1 5510
5. Interaction: Type message in Client Terminal 2 first, then type reply in
   Server Terminal 1.
6. How to Stop: Exits automatically after sending reply; `Ctrl + C` to abort.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Argument (Terminal 1 - Server):
1. args[0] = `5510`
   Meaning: Local TCP port Server listens on.

Interactive Keyboard Input:
- Server Terminal (`Reply:`): `Hello Client`
  Meaning: Reply sent back to the connected Client.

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
- Server displays the Client's message and Client displays the Server's reply.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Display Filter: `tcp.port == 5510`
3. Observe: 3-way handshake (`SYN`, `SYN-ACK`, `ACK`), `[PSH, ACK]` payload
   packets in both directions, and `[FIN, ACK]` teardown.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. What does `server.accept()` return?
A1. A new `Socket` object representing the accepted client connection.
Q2. Why is `server.accept()` called a blocking call?
A2. Execution pauses on `accept()` until a client connects.
Q3. What happens if two servers bind the same port `5510`?
A3. The second throws `java.net.BindException: Address already in use`.
Q4. What is the valid range of TCP port numbers?
A4. 0 to 65535 (0-1023 well-known, 1024-49151 registered, 49152-65535 dynamic).
Q5. Why use `try-with-resources`?
A5. Guarantees `Socket` and `ServerSocket` are closed automatically even if
    an exception occurs.
Q6. What flags appear during TCP connection termination?
A6. `FIN` and `ACK` (typically `[FIN, ACK]` followed by `[ACK]`).
Q7. What does `Integer.parseInt(args[0])` do?
A7. Converts the command-line port argument from `String` to `int`.
Q8. Could `Server` and `Client` run on two different computers?
A8. Yes; replace `127.0.0.1` on Client with the Server computer's LAN IP.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`: Port `5510` is already busy; choose
   another port (e.g., `5520`) on both Server and Client.
2. `ArrayIndexOutOfBoundsException`: Forgot `<port>` arg (`java Server 5510`).
3. `Client: null`: Client exited before typing a line.
4. No packets in Wireshark: Capture on Loopback interface with `tcp.port == 5510`.
================================================================================
*/
