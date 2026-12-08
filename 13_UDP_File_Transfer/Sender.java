import java.net.*;
import java.io.*;
import java.nio.ByteBuffer;

// UDP is unreliable. Add sequence number, ACK, timeout and retry (stop-and-wait).
// Each datagram: 4-byte sequence + up to 1024 file bytes. Empty payload = EOF.
public class Sender {
    static void send(DatagramSocket s, int seq, byte[] data, int n) throws Exception {
        byte[] packet = ByteBuffer.allocate(4+n).putInt(seq).put(data,0,n).array();
        for (int retry = 0; retry < 10; retry++) {
            s.send(new DatagramPacket(packet,packet.length));
            try {
                byte[] ack = new byte[4];
                s.receive(new DatagramPacket(ack,ack.length));
                if (ByteBuffer.wrap(ack).getInt() == seq) return;
            } catch (SocketTimeoutException e) { System.out.println("Retry " + seq); }
        }
        throw new IOException("No ACK for " + seq);
    }
    public static void main(String[] args) throws Exception {
        try (DatagramSocket s = new DatagramSocket(); FileInputStream in = new FileInputStream(args[2])) {
            s.connect(InetAddress.getByName(args[0]),Integer.parseInt(args[1]));
            s.setSoTimeout(500);
            byte[] b = new byte[1024];
            int n, seq = 0;
            while ((n = in.read(b)) != -1) send(s,seq++,b,n);
            send(s,seq,b,0);
            System.out.println("File sent successfully");
        }
    }
}


/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 13 - UDP File Transfer (Script, Text,
                          Audio, Video)
- Aim                   : Write a program using UDP Berkeley Sockets to transfer
                          Script (`.sh`), Text (`.txt`), Audio (`.wav`), and
                          Video (`.mp4`) files between two machines, and inspect
                          traffic in Wireshark.
- Purpose of Program    : Implements reliable Stop-and-Wait ARQ on top of
                          unreliable UDP datagrams using a 4-byte sequence number
                          header + up to 1024-byte chunks, 500 ms timeout, and
                          up to 10 retries per packet (including an empty EOF
                          packet).
- Role of Current File  : Sender (Sender.java) - reads any file, packetizes it
                          with 4-byte integer sequence numbers, retransmits on
                          timeout, and signals EOF with a 4-byte (0-payload) packet.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. UDP (User Datagram Protocol): Connectionless, unreliable, unordered datagram
   transport protocol (RFC 768) with an 8-byte header (Source Port, Dest Port,
   Length, Checksum).
2. Relevant OSI Layer: Layer 4 (UDP) + Application-layer Stop-and-Wait reliability.
3. Why Application Reliability Is Needed Over UDP:
   - UDP does NOT guarantee delivery, ordering, or retransmission.
   - To transfer a file intact over UDP, our application adds:
     (a) 4-byte big-endian sequence number (`0, 1, 2, ...`) in every packet.
     (b) Stop-and-Wait ACK waiting (`setSoTimeout(500)` ms) with retries.
     (c) Empty payload (`4` bytes = sequence number only) to mark EOF.
4. Packet Format in This Code:
   `[ 4-byte int seq | 0..1024 bytes file data ]` -> max 1028 bytes per datagram
   (safely below standard 1500-byte Ethernet MTU to avoid IP fragmentation!).
5. TCP vs UDP File Transfer (Exp 10B/12 vs Exp 13):
   - TCP: Reliability/ordering built into OS kernel; stream-oriented.
   - UDP: Lightweight 8-byte header, datagram-oriented; application must handle
     sequence numbers, ACKs, timeouts, and EOF markers itself.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Helper Method `send(DatagramSocket s, int seq, byte[] data, int n)`:
   - Allocates `ByteBuffer` of size `4 + n`, puts `int seq` (4 bytes) followed
     by `n` bytes of `data`.
   - Retries up to 10 times (`for (int retry = 0; retry < 10; retry++)`):
     - Sends datagram.
     - Waits up to 500 ms for a 4-byte ACK packet.
     - If `ByteBuffer.wrap(ack).getInt() == seq`, returns immediately!
     - On `SocketTimeoutException`, prints `"Retry " + seq` and resends.
   - If all 10 retries fail, throws `IOException("No ACK for " + seq)`.
2. `main(String[] args)`:
   - Opens `DatagramSocket s` and `FileInputStream(args[2])`.
   - Calls `s.connect(ip, port)` and `s.setSoTimeout(500)`.
   - Reads 1024-byte chunks `b`; sends each with `seq++` (`send(s, seq++, b, n)`).
   - After `in.read(b) == -1` (EOF), sends a 0-payload EOF packet:
     `send(s, seq, b, 0)`.
   - Prints `"File sent successfully"`.
3. Hinglish Memory Tricks:
   - "UDP khud retransmit nahi karta! Har chunk ke aage 4-byte `seq` lagao,
     500ms ACK wait karo (max 10 retry), aur last mein 0-data wala EOF packet
     bhejo!"
4. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Stops and throws `IOException` if 10 consecutive retries fail for a single
     packet.
   - Stop-and-Wait sends 1 KB at a time per RTT (slower than pipelined protocols).
   - No `args.length` validation; requires `<host> <port> <sourceFile>`.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Open Two Terminals in `13_UDP_File_Transfer`:
   - Run ONE file type pair at a time; wait for BOTH terminals to exit before
     reusing port `5514`!
3. Compile Once:
   javac Sender.java Receiver.java
4. Run Commands (Terminal 1 Receiver FIRST, Terminal 2 Sender SECOND, localhost):
   - Script (`.sh`):
     T1: java Receiver 5514 received.sh
     T2: java Sender 127.0.0.1 5514 ../samples/sample.sh
   - Text (`.txt`):
     T1: java Receiver 5514 received.txt
     T2: java Sender 127.0.0.1 5514 ../samples/sample.txt
   - Audio (`.wav`):
     T1: java Receiver 5514 received.wav
     T2: java Sender 127.0.0.1 5514 ../samples/sample.wav
   - Video (`.mp4`):
     T1: java Receiver 5514 received.mp4
     T2: java Sender 127.0.0.1 5514 ../samples/sample.mp4
5. Verify Byte-for-Byte Equality (PowerShell example for video):
   (Get-FileHash ../samples/sample.mp4).Hash -eq (Get-FileHash received.mp4).Hash
   (Or `cmp ../samples/sample.mp4 received.mp4` on Linux/Bash.)
6. How to Stop:
   - Sender exits right after EOF ACK; Receiver waits ~2.5s after EOF to
     re-ACK any lost final ACK, then exits automatically.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Arguments (Terminal 2 - Sender):
1. args[0] = `127.0.0.1`
   Meaning: Receiver IP address (`127.0.0.1` for same PC).
2. args[1] = `5514`
   Meaning: Receiver UDP port (`5514`).
3. args[2] = `../samples/sample.sh` (or `sample.txt`, `sample.wav`, `sample.mp4`)
   Meaning: Source file to transfer over UDP.

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 2 (Sender) ---
File sent successfully

--- Terminal 1 (Receiver) ---
Waiting for file...
File received successfully

(Note: If a UDP packet or ACK is lost on a noisy network, Sender prints
 `Retry <seq>` before succeeding; `Receiver` stays open ~2.5s after Sender
 finishes before printing `File received successfully`.)

How to Verify Success:
- Both terminals print success and file hashes / `cmp` confirm byte-for-byte
  equality for all 4 file types (`sample.sh`, `sample.txt`, `sample.wav`,
  `sample.mp4`).

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Capture Timing: Start capture before running `Sender`.
3. Display Filter: `udp.port == 5514`
4. Packets & Fields to Observe:
   - NO TCP handshake (`SYN`/`FIN`) — UDP packets start immediately!
   - UDP Data packets from Sender -> `5514`: UDP Length = `8 + 4 + chunkSize`
     (e.g., `1036` bytes for full 1024-byte chunk). First 4 payload bytes show
     big-endian sequence number (`00 00 00 00`, `00 00 00 01`, ...).
   - 4-byte UDP ACK packets (`UDP Length = 12`) returning from `5514` -> Sender.
   - Final EOF packet: UDP Length = `12` (`8`-byte UDP header + `4`-byte seq,
     0 file bytes).

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why did we add sequence numbers and ACKs to UDP in Experiment 13?
A1. Native UDP provides no reliability, ordering, or retransmission; adding
    sequence numbers, ACKs, and timeouts prevents missing or duplicated chunks.
Q2. Why is the chunk size 1024 bytes instead of 65000 bytes?
A2. `4 + 1024 = 1028` bytes fits comfortably inside a standard 1500-byte
    Ethernet MTU, avoiding IP-level fragmentation.
Q3. How does Receiver know the file transfer has ended?
A3. Sender sends a packet with 0 file bytes (total UDP payload = 4 bytes: just
    the sequence number).
Q4. What does `ByteBuffer.allocate(4 + n).putInt(seq)` do?
A4. Packs the 4-byte integer `seq` in big-endian (network byte order) at the
    start of the datagram buffer.
Q5. What is the timeout and maximum retry count in `Sender.java`?
A5. 500 ms timeout (`setSoTimeout(500)`), up to 10 retries per packet.
Q6. Why do we check `ByteBuffer.wrap(ack).getInt() == seq`?
A6. Ensures the ACK matches the current sequence number rather than a stale/
    delayed ACK from an earlier packet.
Q7. Why isn't `empty.txt` (0 bytes) a problem for this protocol?
A7. `in.read(b)` immediately returns `-1`, Sender sends the 4-byte EOF packet
    (`seq = 0`), and Receiver creates an empty output file cleanly.
Q8. What happens if Receiver exits immediately instead of waiting 2.5 seconds at
    the end?
A8. If the final EOF ACK is lost, Sender would retry and fail with `No ACK`
    even though Receiver already wrote the whole file!

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `IOException: No ACK for 0`:
   - `Receiver` was not started first, or IP/port (`5514`) mismatched.
2. `BindException: Address already in use`:
   - Wait 2.5 seconds for the previous `Receiver` to finish its final timeout
     and exit before starting the next file type on port `5514`!
3. `FileNotFoundException`: Check path `../samples/sample.wav` from inside
   `13_UDP_File_Transfer`.
4. No packets in Wireshark: Select Loopback interface (`Npcap Loopback` / `lo`)
   and filter `udp.port == 5514`.
================================================================================
*/
