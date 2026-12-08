import java.net.*;
import java.io.*;
import java.util.*;

public class Server {
    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);
        System.out.print("Port: ");
        int port = sc.nextInt();

        ServerSocket ss = new ServerSocket(port);
        System.out.println("Waiting for client...");

        Socket s = ss.accept();

        Scanner in = new Scanner(s.getInputStream());
        PrintWriter out = new PrintWriter(s.getOutputStream(), true);

        // Receive and process client requests
        while (in.hasNextLine()) {

            String msg = in.nextLine();

            if (msg.equals("exit"))
                break;

            String[] p = msg.trim().split("\\s+");

            try {
                double a = Double.parseDouble(p[1]);
                double result;

                switch (p[0]) {

                    case "+":
                        result = a + Double.parseDouble(p[2]);
                        break;

                    case "-":
                        result = a - Double.parseDouble(p[2]);
                        break;

                    case "*":
                        result = a * Double.parseDouble(p[2]);
                        break;

                    case "/":
                        double b = Double.parseDouble(p[2]);

                        if (b == 0) {
                            out.println("Error: Division by zero");
                            continue;
                        }

                        result = a / b;
                        break;

                    case "sin":
                        result = Math.sin(Math.toRadians(a));
                        break;

                    case "cos":
                        result = Math.cos(Math.toRadians(a));
                        break;

                    case "tan":
                        if (Math.abs(Math.cos(Math.toRadians(a))) < 1e-10) {
                            out.println("Error: Tan undefined");
                            continue;
                        }

                        result = Math.tan(Math.toRadians(a));
                        break;

                    default:
                        out.println("Invalid operation");
                        continue;
                }

                out.println("Result: " + result);
                System.out.println(msg + " = " + result);
            }
            catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                out.println("Invalid input");
            }
        }

        s.close();
        ss.close();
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
- Purpose of Program    : Listens on a TCP port, accepts a Client connection,
                          parses prefix arithmetic/trigonometric requests,
                          computes results on the server, and sends responses
                          back until `"exit"`.
- Role of Current File  : Server (Server.java) - computation engine handling
                          both Arithmetic (11A) and Trigonometry (11B) requests.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Server-Side Computation Model (RPC / Client-Server):
   - Offloads processing to the Server; Client sends lightweight text requests
     and displays `"Result: ..."` or `"Error: ..."`.
2. Relevant OSI Layer: Layer 4 (TCP) + Layer 7 (Application logic).
3. Trigonometric Edge Case (`tan 90`):
   - Mathematically `tan(theta) = sin(theta) / cos(theta)` is undefined when
     `cos(theta) == 0` (e.g., 90, 270 deg). Because floating-point `cos(pi/2)` is
     `~6.12e-17` (not exact `0.0`), the code checks
     `Math.abs(Math.cos(Math.toRadians(a))) < 1e-10` to catch undefined `tan`!

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Server Startup:
   - Reads `port` interactively via `Scanner`.
   - Opens `ServerSocket ss = new ServerSocket(port)`, prints `"Waiting for client..."`,
     and accepts one `Socket s = ss.accept()`.
2. Request Loop (`while (in.hasNextLine())`):
   - Reads `msg = in.nextLine()`. If `msg.equals("exit")`, breaks and closes.
   - Splits `msg.trim()` on whitespace (`split("\\s+")`) into `String[] p`.
3. Parsing & Switch Evaluation:
   - Parses `double a = Double.parseDouble(p[1])`.
   - `switch (p[0])`:
     - `+`, `-`, `*`: parses `p[2]` and computes `a op b`.
     - `/`: parses `b = Double.parseDouble(p[2])`; if `b == 0` replies
       `"Error: Division by zero"` and `continue`s.
     - `sin`, `cos`: computes `Math.sin/cos(Math.toRadians(a))`.
     - `tan`: checks `Math.abs(Math.cos(Math.toRadians(a))) < 1e-10` ->
       `"Error: Tan undefined"`; else computes `Math.tan(Math.toRadians(a))`.
     - `default`: replies `"Invalid operation"` and `continue`s.
   - Sends `"Result: " + result` to Client and logs `msg + " = " + result`.
4. Error Handling:
   - Catches `NumberFormatException | ArrayIndexOutOfBoundsException` -> sends
     `"Invalid input"` to Client.
5. Hinglish Memory Tricks:
   - "`p[0]` = operator, `p[1]` = pehla number (`a`), `p[2]` = dusra number (`b`)."
   - "`tan` mein `cos < 1e-10` check karo kyunki `Math.cos(pi/2)` exact 0 nahi
     hota!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Uses interactive `Scanner` prompt (`Port:`), NOT CLI args.
   - Single-client server: serves one Client and exits after `"exit"`.
   - If user sends `sqrt 16` or `abc 10`, `p[1]` parses `10` and `default` returns
     `"Invalid operation"`, whereas `abc xyz` returns `"Invalid input"`.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Compile Once in `11_TCP_Calculators`:
   javac Server.java Client.java
3. Terminal 1 (Server - start FIRST):
   java Server
   (Enter Port `5512`.)
4. Terminal 2 (Client - start SECOND, localhost `127.0.0.1`):
   java Client
   (Enter Server IP `127.0.0.1`, Port `5512`, then expressions, then `exit`.)
5. How to Stop: Exits automatically when Client sends `exit`; else `Ctrl + C`.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Terminal 1 (`java Server`):
1. Port: 5512
   Meaning: TCP port Server listens on.

Received from Client (`java Client` on `127.0.0.1:5512`):
- `+ 10 20`, `- 10 3`, `* 4 5`, `/ 10 2`, `/ 5 0`, `sin 30`, `cos 60`,
  `tan 45`, `tan 90`, `exit`.

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 1 (Server) ---
Port: 5512
Waiting for client...
+ 10 20 = 30.0
- 10 3 = 7.0
* 4 5 = 20.0
/ 10 2 = 5.0
sin 30 = 0.49999999999999994
cos 60 = 0.5000000000000001
tan 45 = 0.9999999999999999

(Note: Error cases like `/ 5 0` and `tan 90` send `"Error: ..."` to Client
 without printing an `=` line on Server.)

How to Verify Success:
- Server logs each valid calculation with `=` and closes cleanly after Client
  sends `exit`.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Display Filter: `tcp.port == 5512`
3. Observe: 3-way handshake, `[PSH, ACK]` request/result lines, and `FIN-ACK`
   teardown on `exit`.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why does `tan 90` check `Math.abs(Math.cos(Math.toRadians(a))) < 1e-10`?
A1. Because `Math.toRadians(90)` is a floating-point approximation of `pi/2`, so
    `Math.cos(...)` is `6.12e-17` instead of `0`; without that threshold,
    `Math.tan(90)` would print `1.63e16` instead of an error!
Q2. What does `split("\\s+")` do?
A2. Splits the input string on one or more whitespace characters (handles extra
    spaces cleanly).
Q3. Why are `NumberFormatException` and `ArrayIndexOutOfBoundsException` caught?
A3. Handles missing operands (like `+ 5` or empty lines) and non-numeric tokens
    (like `+ a b`) without crashing the Server.
Q4. Why do we convert degrees to radians?
A4. Java's `Math` trig methods expect radians (`radians = degrees * pi / 180`).
Q5. What happens if a second client connects while the first is active?
A5. This single-threaded Server calls `ss.accept()` only once, so a second
    client waits/fails after the first closes. (Compare with `18_TCP_Chat` or
    multi-threaded servers.)
Q6. What keyword terminates the session?
A6. `exit`.
Q7. What does `ServerSocket` vs `Socket` represent?
A7. `ServerSocket` listens for incoming connection requests; `Socket` is the
    accepted per-client connection.
Q8. What TCP port is used in our example?
A8. `5512` (any unused port 1024-65535 works if matched on both sides).

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `BindException: Address already in use`: Port `5512` is busy; pick another.
2. Client complains `Connection refused`: Server wasn't started first.
3. `Invalid input` on valid numbers: Check prefix order (`+ 10 20`).
4. Server stays open forever: Client aborted without sending `exit`; press
   `Ctrl + C`.
================================================================================
*/
