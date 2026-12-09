import java.net.*;
import java.io.*;
import java.util.Scanner;

// TCP full-duplex chat: send and receive concurrently using two threads.
public class Client {
    public static void main(String[] args) throws Exception {
        try (Socket s = new Socket(args[0],Integer.parseInt(args[1]))) {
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

javac Client.java Server.java
java Server 5000
java Client localhost 5000
/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 18 - TCP Multithreaded Chat
- Aim                   : Write a program using TCP Berkeley socket primitives
                          for full-duplex multithreaded chat and capture
                          packets using Wireshark.
- Purpose of Program    : Connects to the chat Server over TCP and runs two
                          concurrent threads (background receiver thread + main
                          keyboard sender thread) for full-duplex chat until
                          `/quit`.
- Role of Current File  : Chat Client (Client.java) - connects to `Server.java`
                          and exchanges messages concurrently.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Full-Duplex TCP Communication:
   - A single TCP `Socket` provides two independent byte streams:
     `s.getInputStream()` (receive) and `s.getOutputStream()` (send).
   - Running a separate thread for `in.readLine()` and the main thread for
     `sc.nextLine()` + `out.println()` achieves full-duplex chat.
2. Relevant OSI Layer: Layer 4 (TCP) + Layer 7 (newline-framed chat).

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Connects `Socket s = new Socket(args[0], Integer.parseInt(args[1]))`.
2. Creates `BufferedReader in` and `PrintWriter out` (`autoFlush = true`).
3. Starts daemon `Thread receiver`: reads lines until `null` or `"/quit"`,
   prints `"Peer: " + line`, then prints `"Chat ended"` and calls `System.exit(0)`.
4. Main thread reads `Scanner(System.in)` lines, sends via `out.println(msg)`,
   and breaks on `"/quit"`.
5. Hinglish Memory Tricks:
   - "Main thread = Send (`out.println`), Daemon thread = Receive (`in.readLine`);
     `/quit` pe dono band!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - No `args.length` check (needs `<host> <port>`).
   - 1-to-1 chat with `Server.java` only.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Compile Once in `18_TCP_Chat`:
   javac Server.java Client.java
3. Terminal 1 (Server - start FIRST):
   java Server 5518
4. Terminal 2 (Client - start SECOND, localhost `127.0.0.1`):
   java Client 127.0.0.1 5518
5. Chatting: Type messages in either terminal freely; type `/quit` to exit.
6. How to Stop: `/quit` on either side, or `Ctrl + C`.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Arguments (Terminal 2 - Client):
1. args[0] = `127.0.0.1`
   Meaning: Server IP address (same PC).
2. args[1] = `5518`
   Meaning: Matching TCP port of `Server`.

Interactive Chat Input:
- Any message line -> sent immediately to Server.
- `/quit` -> exits Client and notifies Server to end chat.

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 2 (Client) ---
Type messages; /quit to exit
Hello Server!
Peer: Hi Client, welcome!
/quit

--- Terminal 1 (Server) ---
Waiting for client...
Type messages; /quit to exit
Peer: Hello Server!
Hi Client, welcome!
Chat ended

How to Verify Success:
- Both terminals send/receive simultaneously without blocking each other and
  close cleanly upon `/quit`.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Display Filter: `tcp.port == 5518`
3. Observe: 3-way handshake, bidirectional `[PSH, ACK]` chat payloads, `/quit`,
   and `[FIN, ACK]` teardown.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why do we run `receiver` in a separate `Thread`?
A1. So incoming messages from the Server appear immediately even while the user
    is idle or typing on `System.in`.
Q2. What happens if `/quit` is typed by the Client?
A2. Client sends `"/quit"`, breaks out of its loop, and closes `Socket s`;
    Server's receiver thread detects `"/quit"` (or EOF), prints `"Chat ended"`,
    and exits.
Q3. How is a `Thread` defined in `Client.java`?
A3. Using a Java 8 lambda expression `new Thread(() -> { ... })` implementing
    `Runnable.run()`.
Q4. Why is `Client` able to send and receive simultaneously over one `Socket`?
A4. TCP sockets are full-duplex: input stream and output stream operate
    independently.
Q5. What is the difference between `thread.start()` and `thread.run()`?
A5. `start()` spawns a new OS/JVM thread; calling `run()` directly would execute
    synchronously on the main thread and block sending!
Q6. Why is `127.0.0.1` used?
A6. Loopback IPv4 address for testing both Server and Client on the same PC.
Q7. What happens if `Server` isn't started before `Client`?
A7. `ConnectException: Connection refused`.
Q8. What Wireshark feature shows the entire chat transcript in order?
A8. Right-click a packet -> Follow -> TCP Stream.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `ConnectException: Connection refused`: Start `java Server 5518` first.
2. `ArrayIndexOutOfBoundsException`: Pass `<host> <port>` (`127.0.0.1 5518`).
3. No packets in Wireshark: Capture on Loopback with `tcp.port == 5518`.
================================================================================
*/
