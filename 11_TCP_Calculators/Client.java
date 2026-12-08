import java.net.*;
import java.io.*;
import java.util.*;

public class Client {
    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);

        System.out.print("Server IP: ");
        String ip = sc.nextLine();

        System.out.print("Port: ");
        int port = Integer.parseInt(sc.nextLine());

        Socket s = new Socket(ip, port);

        Scanner in = new Scanner(s.getInputStream());
        PrintWriter out = new PrintWriter(s.getOutputStream(), true);

        System.out.println("Arithmetic: + - * /");
        System.out.println("Trigonometry: sin cos tan (degrees)");
        System.out.println("Example: + 10 20 or sin 30");

        while (sc.hasNextLine()) {

            String msg = sc.nextLine().trim();

            out.println(msg);

            if (msg.equals("exit"))
                break;

            System.out.println(in.nextLine());
        }

        s.close();
    }
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 11 - TCP Calculators (Arithmetic &
                          Trigonometry)
- Aim                   : Write a TCP client-server program using Berkeley socket
                          primitives to perform Arithmetic (+, -, *, /) and
                          Trigonometric (sin, cos, tan) calculations, and inspect
                          traffic in Wireshark.
- Purpose of Program    : Connects interactively to the calculator Server over
                          TCP, reads mathematical expressions from the user,
                          sends each line to the Server, and prints the Server's
                          computed result until `"exit"` is entered.
- Role of Current File  : Client (Client.java) - interactive user front-end
                          communicating with `Server.java` over TCP.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Request-Response Client-Server Architecture over TCP:
   - Client connects once (persistent TCP session), sends multiple request lines
     (`+ 10 20`, `sin 30`), and receives one response line per request until
     termination (`exit`).
2. Relevant OSI Layer: Layer 4 (TCP) + Layer 7 (Custom text-based request/
   response application protocol).
3. Angle Conversion Formula:
   - Java `Math.sin()`, `Math.cos()`, `Math.tan()` take RADIANS, not degrees!
   - `radians = degrees * (pi / 180)` (handled via `Math.toRadians(a)`).
4. Persistent vs Non-Persistent Connection:
   - This calculator reuses ONE TCP connection for all expressions (persistent
     session), avoiding repeated 3-way handshake overhead per calculation.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Interactive Connection Setup:
   - Uses `Scanner sc` to prompt `"Server IP: "` (`ip`) and `"Port: "` (`port`).
   - Opens `Socket s = new Socket(ip, port)`.
   - Creates `Scanner in` for Server responses and `PrintWriter out` (`autoFlush
     = true`) for sending requests.
2. Expression Loop (`while (sc.hasNextLine())`):
   - Prints menu hint (`Arithmetic: + - * /`, `Trigonometry: sin cos tan (degrees)`).
   - Reads line `msg = sc.nextLine().trim()`, sends `out.println(msg)`.
   - If `msg.equals("exit")`: `break`s out of loop and closes `Socket s`.
   - Otherwise reads and prints `in.nextLine()` (e.g., `"Result: 30.0"`).
3. Hinglish Memory Tricks:
   - "Prefix notation use hoti hai: operator PEHLE (`+ 10 20`, `sin 30`),
     aur band karne ke liye `exit` likho (NOT `bye`)!"
4. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Uses interactive `Scanner` prompts (`Server IP:`, `Port:`), NOT CLI args.
   - Quit command is `"exit"` (old notes mentioning `"bye"` are incorrect for
     this code; typing `"bye"` sends it to Server which replies `"Invalid input"`).
   - If user presses Enter on an empty line, Server replies `"Invalid input"`.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Open Two Terminals in `11_TCP_Calculators`:
   - Terminal 1 and Terminal 2 in the SAME folder.
3. Compile Once:
   javac Server.java Client.java
4. Start Server FIRST in Terminal 1:
   java Server
   (When prompted `Port:`, enter `5512`.)
5. Start Client SECOND in Terminal 2 (localhost `127.0.0.1`):
   java Client
   (When prompted `Server IP:`, enter `127.0.0.1`; `Port:`, enter `5512`.)
6. Enter Operations (one per line, operator FIRST):
   + 10 20
   sin 30
   exit
7. How to Stop:
   - Type `exit` in Client Terminal 2; BOTH Client and Server exit cleanly!

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Terminal 1 (`java Server`):
1. Port: 5512
   Meaning: TCP port Server listens on.

Terminal 2 (`java Client`):
1. Server IP: 127.0.0.1
   Meaning: Same PC (localhost).
2. Port: 5512
   Meaning: Must match Server's port (`5512`).
3. Expressions (prefix format, one per line):
   - `+ 10 20`   -> Addition: 10 + 20
   - `- 10 3`    -> Subtraction: 10 - 3
   - `* 4 5`     -> Multiplication: 4 * 5
   - `/ 10 2`    -> Division: 10 / 2
   - `/ 5 0`     -> Division by zero error test
   - `sin 30`    -> Sine of 30 degrees
   - `cos 60`    -> Cosine of 60 degrees
   - `tan 45`    -> Tangent of 45 degrees
   - `tan 90`    -> Undefined tangent error test
   - `exit`      -> Ends session cleanly on both sides

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 2 (Client) ---
Server IP: 127.0.0.1
Port: 5512
Arithmetic: + - * /
Trigonometry: sin cos tan (degrees)
Example: + 10 20 or sin 30
+ 10 20
Result: 30.0
- 10 3
Result: 7.0
* 4 5
Result: 20.0
/ 10 2
Result: 5.0
/ 5 0
Error: Division by zero
sin 30
Result: 0.49999999999999994
cos 60
Result: 0.5000000000000001
tan 45
Result: 0.9999999999999999
tan 90
Error: Tan undefined
exit

How to Verify Success:
- All arithmetic and trigonometric queries return `"Result: ..."` (with IEEE
  754 floating-point precision), invalid divisions/tan(90) return `"Error: ..."`,
  and typing `exit` terminates both terminals.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Capture Timing: Start before launching `java Client`.
3. Display Filter: `tcp.port == 5512`
4. Observe:
   - Single 3-way handshake (`SYN`, `SYN-ACK`, `ACK`) when `Client` connects.
   - Multiple `[PSH, ACK]` request/response pairs (`+ 10 20` -> `Result: 30.0`,
     `sin 30` -> `Result: 0.49999999999999994`) inside the same TCP stream
     (Right-click packet > Follow > TCP Stream to see full session!).
   - `exit` packet followed by `FIN-ACK` connection termination.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Does this program establish a new TCP connection for every calculation?
A1. No; it keeps one persistent `Socket` open across all requests until `exit`.
Q2. Why does `sin 30` print `0.49999999999999994` instead of exact `0.5`?
A2. Because `Math.toRadians(30)` and `Math.sin()` use 64-bit IEEE 754 binary
    floating-point arithmetic, introducing tiny rounding error.
Q3. What format must inputs follow in this calculator?
A3. Prefix format separated by spaces: `<operator> <num1> [<num2>]` (e.g.
    `+ 10 20` or `sin 30`).
Q4. What command closes the Client and Server cleanly?
A4. `exit`.
Q5. Why does `Server` receive degrees and call `Math.toRadians(a)`?
A5. Java's `Math.sin/cos/tan` expect angles in radians (`degrees * pi / 180`).
Q6. What happens if you enter `10 + 20` instead of `+ 10 20`?
A6. `Double.parseDouble(p[1])` fails on `"+"`, catching `NumberFormatException`
    and returning `"Invalid input"`.
Q7. Why must `PrintWriter` have `autoFlush = true`?
A7. So every `out.println(msg)` flushes immediately over the socket instead of
    waiting in memory while `in.nextLine()` blocks for a reply (deadlock!).
Q8. How can you inspect the whole calculator conversation in Wireshark?
A8. Right-click any packet matching `tcp.port == 5512` -> Follow -> TCP Stream.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `ConnectException: Connection refused`: Start `java Server` FIRST and enter
   the exact same port (`5512`).
2. `Invalid input` returned for `+ 10 20`: Ensure spaces separate tokens and
   operator is first (`+ 10 20`, not `+10 20` or `10 + 20`).
3. Typing `bye` prints `Invalid input` instead of quitting: The exit keyword in
   this code is `exit`, not `bye`.
4. Running `java Client 127.0.0.1 5512` still asks `Server IP:`: Program uses
   interactive `Scanner` input, not CLI args.
================================================================================
*/
