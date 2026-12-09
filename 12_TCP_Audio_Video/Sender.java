import java.net.*;
import java.io.*;

// TCP transfers any file as bytes. Send size first, then file chunks.
// Arguments: host port sourceFile.
public class Sender {
    public static void main(String[] args) throws Exception {
        File file = new File(args[2]);
        try (FileInputStream in = new FileInputStream(file);
             Socket s = new Socket(args[0],Integer.parseInt(args[1]))) {
            DataOutputStream out = new DataOutputStream(s.getOutputStream());
            out.writeLong(file.length());
            byte[] b = new byte[4096];
            int n;
            while ((n = in.read(b)) != -1) out.write(b,0,n);
            out.flush();
            // Receiver confirms that the entire file was written.
            if (s.getInputStream().read() == 1) System.out.println("File sent successfully");
            else System.out.println("Transfer not confirmed");
        }
    }
}

java Receiver 5000 received.mp3
java Sender localhost 5000 song.mp3

/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 12 - TCP Audio and Video File Transfer
                          (12A Audio, 12B Video)
- Aim                   : Write a TCP program using Berkeley socket primitives
                          for Audio file transfer (12A) and Video file transfer
                          (12B), and capture traffic using Wireshark.
- Purpose of Program    : Transfers binary multimedia files (`.wav` audio, `.mp4`
                          video, or any binary file) reliably by sending the
                          64-bit file length first, then 4 KB raw byte chunks,
                          and verifying a 1-byte completion confirmation.
- Role of Current File  : Sender / Client (Sender.java) - transmits `.wav` or
                          `.mp4` bytes to `Receiver.java` over TCP.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Multimedia File Transfer vs Real-Time Streaming:
   - This experiment performs reliable TCP FILE TRANSFER: the entire audio/
     video file is transferred intact to disk before playback.
   - Real-time media streaming (e.g., RTP/UDP) prioritizes low latency and can
     tolerate minor packet loss, whereas TCP guarantees 100% byte-for-byte
     accuracy (critical for saving/downloading `.wav`/`.mp4` files).
2. Relevant OSI Layer: Layer 4 (TCP) + Layer 7 (8-byte length prefix framing).
3. Why Exact Same Code Works for Audio & Video:
   - At the socket layer, `.wav`, `.mp4`, `.txt`, and `.bin` are all raw byte
     sequences (`byte[]`). `FileInputStream` / `DataOutputStream` transmit raw
     bytes without inspecting media codecs.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Open Source Media File & TCP Socket:
   - `File file = new File(args[2])` (e.g., `../samples/sample.wav` or
     `../samples/sample.mp4`).
   - Connects `Socket s` to `(args[0], Integer.parseInt(args[1]))`.
2. Send Size + Byte Chunks:
   - `out.writeLong(file.length())` sends exact 8-byte file length.
   - Reads chunks of up to 4096 bytes into `byte[] b` and writes exact `n`
     bytes (`out.write(b, 0, n)`), then flushes.
3. Confirmation:
   - Reads 1 byte via `s.getInputStream().read()`; `== 1` prints
     `"File sent successfully"`.
4. Hinglish Memory Tricks:
   - "Audio ho ya Video, network ke liye sab `bytes` hain! Size (`writeLong`)
     bhejo -> 4KB chunks bhejo -> confirmation (`1`) lo!"
5. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Identical code to `10_TCP_Hello_File/File/Sender.java`.
   - File transfer only (not real-time RTP streaming).
   - No `args.length` validation; requires `<host> <port> <sourceFile>`.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Open Two Terminals in `12_TCP_Audio_Video`:
   - Confirm `../samples/sample.wav` and `../samples/sample.mp4` exist.
3. Compile Once:
   javac Sender.java Receiver.java
4. Part 12A — Audio Transfer (`.wav`):
   - Terminal 1 (Receiver FIRST): `java Receiver 5513 received.wav`
   - Terminal 2 (Sender SECOND):  `java Sender 127.0.0.1 5513 ../samples/sample.wav`
5. Part 12B — Video Transfer (`.mp4`):
   - Terminal 1 (Receiver FIRST): `java Receiver 5513 received.mp4`
   - Terminal 2 (Sender SECOND):  `java Sender 127.0.0.1 5513 ../samples/sample.mp4`
6. Verify Byte-for-Byte & Play Media:
   - PowerShell:
     `(Get-FileHash ../samples/sample.wav).Hash -eq (Get-FileHash received.wav).Hash`
     `(Get-FileHash ../samples/sample.mp4).Hash -eq (Get-FileHash received.mp4).Hash`
   - Linux/Bash: `cmp ../samples/sample.wav received.wav` and `cmp ../samples/sample.mp4 received.mp4`.
   - Open `received.wav` / `received.mp4` in a media player to confirm playback.
7. How to Stop: Both exit automatically when transfer completes.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Arguments (Terminal 2 - Sender):
1. args[0] = `127.0.0.1`
   Meaning: Receiver IP (localhost on same PC).
2. args[1] = `5513`
   Meaning: Receiver TCP port (`5513`).
3. args[2] = `../samples/sample.wav` (for 12A) or `../samples/sample.mp4` (for 12B)
   Meaning: Source audio or video file to send.

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
--- Terminal 1 (Receiver) ---
Waiting for sender...
File received successfully

--- Terminal 2 (Sender) ---
File sent successfully

How to Verify Success:
- Both terminals print success, file hashes match `True` (identical bytes), and
  `received.wav` / `received.mp4` play without corruption.

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: `Adapter for loopback traffic capture` (Windows) or `lo` (Linux).
2. Capture Timing: Start before running `Sender`.
3. Display Filter: `tcp.port == 5513`
4. Observe:
   - `SYN`, `SYN-ACK`, `ACK` handshake.
   - Multi-segment TCP data stream (`16,044 B` for `sample.wav`, `12,788 B`
     for `sample.mp4`, plus 8-byte length prefix) with increasing TCP Sequence
     numbers and periodic Receiver ACKs.
   - `0x01` confirmation byte + `FIN-ACK` teardown.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Why does the same Java code handle both audio (`.wav`) and video (`.mp4`)?
A1. Both are binary byte streams; sockets transfer raw bytes regardless of
    multimedia format.
Q2. What is the difference between file transfer over TCP and live streaming?
A2. TCP file transfer guarantees 100% reliable, ordered delivery before
    playback; live streaming (UDP/RTP) trades reliability for low latency.
Q3. Why is `FileOutputStream`/`FileInputStream` used instead of text streams?
A3. Text `Reader`/`Writer` classes apply character encoding and corrupt binary
    audio/video headers and frames.
Q4. Why send `file.length()` (`writeLong`) before the media payload?
A4. Tells Receiver the exact byte count so it knows when the media file ends
    and can return an application confirmation byte (`1`).
Q5. What buffer size does `Sender.java` use per read/write?
A5. 4096 bytes (4 KB).
Q6. How do you verify the transferred `.mp4` wasn't subtly corrupted?
A6. Compare hashes (`Get-FileHash` / `cmp` / `sha256sum`) against the original
    and open in a media player.
Q7. What happens if `Receiver` is not started before `Sender`?
A7. `Sender` throws `java.net.ConnectException: Connection refused`.
Q8. What happens if you set Receiver's output path to `../samples/sample.wav`
    on the same PC?
A8. `FileOutputStream` truncates/overwrites the source file! Always use a
    different path like `received.wav`.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `FileNotFoundException`: Verify relative path `../samples/sample.wav` from
   inside `12_TCP_Audio_Video`.
2. `ConnectException: Connection refused`: Start `Receiver` first on port `5513`.
3. Media file won't play: Check you didn't overwrite source with same path, and
   wait for `"File received successfully"` before opening the file.
4. No packets in Wireshark: Capture on Loopback interface and filter `tcp.port == 5513`.
================================================================================
*/
