import java.net.*;
import java.io.*;
import java.util.Scanner;

// TCP full-duplex chat: send and receive concurrently using two threads.
public class Server {
    public static void main(String[] args) throws Exception {
        try (ServerSocket server = new ServerSocket(Integer.parseInt(args[0]))) {
            System.out.println("Waiting for client...");
            try (Socket s = server.accept()) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                    PrintWriter out = new PrintWriter(s.getOutputStream(),true);
                    // Separate receive thread; main thread sends keyboard input.
                    Thread receiver = new Thread(() -> {
                        try {
                            String line;
                            while ((line = in.readLine()) != null && !line.equals("/quit"))
                                System.out.println("Peer: " + line);
                        } catch (IOException e) { System.out.println("Disconnected"); }
                        System.out.println("Chat ended");
                        System.exit(0); // Stop even if main thread is waiting on keyboard input.
                    });
                    receiver.setDaemon(true); receiver.start();
                    Scanner sc = new Scanner(System.in);
                    System.out.println("Type messages; /quit to exit");
                    while (sc.hasNextLine()) {
                        String msg = sc.nextLine(); out.println(msg);
                        if (msg.equals("/quit")) break;
                    }
            }
        }
    }
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 18 - TCP Multithreaded Chat
- Aim                   : Write a program using TCP Berkeley socket primitives
                          for full-duplex multithreaded chat and capture
                          packets using Wireshark.
- Purpose of Program    : Listens for a TCP client connection and spawns a
                          dedicated background receiver thread while the main
                          thread reads keyboard input, allowing both peers to
                          send and receive messages simultaneously (full-duplex)
                          until either side types `/quit`.
- Role of Current File  : Chat Server (Server.java) - accepts one TCP chat
                          client and runs concurrent send/receive threads
                          (paired with `Client.java`).

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Why Multithreading Is Needed for Chat:
   - Both `Scanner.nextLine()` (keyboard) and `BufferedReader.readLine()`
     (network socket) are BLOCKING calls!
   - A single-threaded chat forces strict turn-taking (half-duplex). Using two
     threads (one reading socket, one reading keyboard) enables true
     full-duplex asynchronous chat.
2. Relevant OSI Layer: Layer 4 (TCP) + Layer 7 (line-delimited chat text).
3. Daemon Thread (`receiver.setDaemon(true)`):
   - A daemon thread does not block JVM shutdown when the main thread exits.
     Here, `receiver` also calls `System.exit(0)` when peer sends `/quit` or
     disconnects because the main thread may still be blocked on `System.in`.
4. TCP Chat vs UDP Chat (Exp 18 vs Exp 19):
   - TCP Chat: Asymmetric Server (`ServerSocket`) + Client (`Socket`), 3-way
     handshake, guaranteed ordered delivery, reliable `/quit` detection via EOF
     or `/quit`.
   - UDP Chat: Symmetric `Peer` class on both sides, no handshake, best-effort
     (if `/quit` packet is lost, other peer stays open).

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Accept Connection:
   - Opens `ServerSocket` on `args[0]`, prints `"Waiting for client..."`, accepts
     `Socket s`.
   - Sets up `BufferedReader in` and auto-flushing `PrintWriter out`.
2. Receiver Thread (Background Thread):
   - Loops `while ((line = in.readLine()) != null && !line.equals("/quit"))`
     and prints `"Peer: " + line`.
   - When peer sends `/quit` or closes socket (`null`), prints `"Chat ended"`
     and calls `System.exit(0)` (terminates immediately even while main thread
     is blocked waiting on `sc.nextLine()`!).
   - Marked `setDaemon(true)` and started (`receiver.start()`).
3. Main Sender Thread:
   - Reads lines from `Scanner(System.in)`, sends each via `out.println(msg)`.
   - If `msg.equals("/quit")`, breaks out of loop and closes sockets cleanly.
4. Hinglish Memory Tricks:
   - "Do threads = Full-Duplex chat: Main thread keyboard se `out.println`,
     Receiver thread socket se `in.readLine`!"
   - "Receiver mein `System.exit(0)` zaroori hai kyunki main thread `Scanner` pe
     blocked rehta hai!"
5. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Two-peer chat only (1 Server + 1 Client), NOT a multi-client chat room.
   - No `args.length` validation (needs `<port>`).
   - If user types `/quit` locally on Server, `break` closes `Socket s`, which
     triggers `null` or `IOException` on Client's receiver thread (`Chat ended`).

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Open Two Terminals in `18_TCP_Chat`:
   javac Server.java Client.java
3. Terminal 1 (Server - start FIRST):
   java Server 5518
4. Terminal 2 (Client - start SECOND, localhost `127.0.0.1`):
   java Client 127.0.0.1 5518
5. Chatting:
   - Once connected, both terminals display `"Type messages; /quit to exit"`.
   - Type messages in EITHER terminal in ANY order and press Enter!
6. How to Stop:
   - Type `/quit` in either terminal (both exit cleanly), or press `Ctrl + C`.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Argument (Terminal 1 - Server):
1. args[0] = `5518`
   Meaning: TCP port Server listens on.

Interactive Chat Input (either terminal, any order):
- Server types: `Hi Client, welcome!`
- Client types: `Hello Server!`
- Either types: `/quit` (terminates chat on both terminals).

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 1 (Server) ---
Waiting for client...
Type messages; /quit to exit
Peer: Hello Server!
Hi Client, welcome!
Peer: How are you?
/quit

--- Terminal 2 (Client) ---
Type messages; /quit to exit
Hello Server!
Peer: Hi Client, welcome!
How are you?
Chat ended

How to Verify Success:
- Messages typed in either terminal appear immediately in the other as
  `Peer: ...` without waiting for turns, and typing `/quit` closes both sides.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Capture Timing: Start before launching `Client`.
3. Display Filter: `tcp.port == 5518`
4. Observe:
   - 3-way handshake (`SYN`, `SYN-ACK`, `ACK`).
   - Bidirectional `[PSH, ACK]` packets carrying chat lines in arbitrary order
     (full-duplex TCP!).
   - `/quit` payload followed by `[FIN, ACK]` teardown.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why is multithreading used in this TCP chat program?
A1. Because keyboard reading (`Scanner.nextLine()`) and socket reading
    (`in.readLine()`) are both blocking operations; two threads let us send and
    receive simultaneously (full-duplex).
Q2. What is the difference between Half-Duplex and Full-Duplex chat?
A2. Half-duplex requires alternating turns (like Exp 10A Hello); full-duplex
    allows both peers to send anytime independently.
Q3. Why does the receiver thread call `System.exit(0)`?
A3. Because the main thread is blocked on `sc.nextLine()` waiting for keyboard
    input; `System.exit(0)` exits the JVM immediately when the peer quits.
Q4. What does `receiver.setDaemon(true)` do?
A4. Marks the thread as a background daemon thread so it won't prevent the JVM
    from exiting when the main thread finishes on `/quit`.
Q5. Why must `PrintWriter` have `autoFlush = true`?
A5. Sends each typed chat line immediately over TCP without waiting for the
    output buffer to fill up.
Q6. What does `in.readLine()` return when the remote peer closes the socket?
A6. `null` (end-of-stream), exiting the `while` loop cleanly.
Q7. Can multiple clients join this Server simultaneously?
A7. No; `server.accept()` is called once, making it a 1-to-1 two-peer chat.
Q8. What happens if `Client` runs before `Server`?
A8. `Client` throws `ConnectException: Connection refused`.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`: Port `5518` busy; change port on
   both Server and Client.
2. `ArrayIndexOutOfBoundsException`: Forgot `<port>` (`java Server 5518`).
3. Compiled wrong folder's `Server.java`: Ensure terminal `pwd` is `18_TCP_Chat`
   (not `10_TCP_Hello_File/Hello` or `11_TCP_Calculators`).
4. No packets in Wireshark: Select Loopback interface and filter `tcp.port == 5518`.
================================================================================
*/
