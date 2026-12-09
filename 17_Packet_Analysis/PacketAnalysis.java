import java.io.*;
import java.nio.*;
import java.util.Arrays;
import java.net.InetAddress;

// Reads classic PCAP (Ethernet link type 1). IPv4 -> TCP(6) or UDP(17).
// Network header numbers are big endian; PCAP file byte order may differ.
public class PacketAnalysis {
    static int u(byte[] b, int i) { return b[i] & 255; }
    static int word(byte[] b,int i) { return u(b,i)*256+u(b,i+1); }
    static String mac(byte[] b,int i) {
        String s = "";
        for (int j = 0; j < 6; j++) {
            if (j > 0) s += ":";
            s += String.format("%02x",u(b,i+j));
        }
        return s;
    }
    static String ip(byte[] b,int i) throws Exception {
        return InetAddress.getByAddress(Arrays.copyOfRange(b,i,i+4)).getHostAddress();
    }
    static void parse(byte[] b) throws Exception {
        if (b.length < 14) return;
        int type = word(b,12), p = 14;
        System.out.printf("Ethernet: %s -> %s, type=0x%04x%n",mac(b,6),mac(b,0),type);
        if (type != 0x0800 || b.length < p+20 || (u(b,p)>>4) != 4) return;
        int ihl = (u(b,p)&15)*4, total = word(b,p+2), protocol = u(b,p+9);
        if (ihl < 20 || total < ihl || b.length < p+total) { System.out.println("Truncated/invalid IPv4"); return; }
        System.out.println("IPv4: " + ip(b,p+12) + " -> " + ip(b,p+16) + ", TTL=" + u(b,p+8) + ", IHL=" + ihl + ", total=" + total + ", protocol=" + protocol);
        if ((word(b,p+6)&0x3fff) != 0) { System.out.println("Fragment: skipped"); return; }
        int t = p+ihl, len = total-ihl;
        if (protocol == 6 && len >= 20) {
            int h = (u(b,t+12)>>4)*4;
            if (h < 20 || h > len) return;
            System.out.printf("TCP: %d -> %d, seq=%d, ACK=%d, flags=0x%02x, header=%d, payload=%d%n",word(b,t),word(b,t+2),ByteBuffer.wrap(b,t+4,4).getInt()&0xffffffffL,ByteBuffer.wrap(b,t+8,4).getInt()&0xffffffffL,u(b,t+13),h,len-h);
        } else if (protocol == 17 && len >= 8) {
            int size = word(b,t+4);
            if (size < 8 || size > len) return;
            System.out.println("UDP: " + word(b,t) + " -> " + word(b,t+2) + ", length=" + size + ", payload=" + (size-8));
        }
    }
    public static void main(String[] args) throws Exception {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(args[0])))) {
            byte[] header = new byte[24]; in.readFully(header);
            ByteBuffer h = ByteBuffer.wrap(header);
            int magic = h.getInt();
            if (magic == 0xd4c3b2a1 || magic == 0x4d3cb2a1) h.order(ByteOrder.LITTLE_ENDIAN);
            else if (magic != 0xa1b2c3d4 && magic != 0xa1b23c4d) throw new IOException("Save as classic pcap, not pcapng");
            if (h.getInt(20) != 1) throw new IOException("Ethernet capture required");
            int count = 0;
            while (true) {
                byte[] record = new byte[16];
                int first = in.read(); if (first == -1) break;
                record[0] = (byte)first; in.readFully(record,1,15);
                int size = ByteBuffer.wrap(record).order(h.order()).getInt(8);
                if (size < 0 || size > 16*1024*1024) throw new IOException("Invalid capture length");
                byte[] frame = new byte[size]; in.readFully(frame);
                System.out.println("\nPacket " + ++count); parse(frame);
            }
        }
    }
}

javac PacketAnalysis.java
java PacketAnalysis sample_ethernet.pcap

/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 17 - Program to Analyze Captured Wireshark
                          Packet Formats (Ethernet, IP, TCP, UDP)
- Aim                   : Write a program to parse and analyze Ethernet, IPv4,
                          TCP, and UDP packet headers from a Wireshark-captured
                          `.pcap` file.
- Purpose of Program    : Reads a classic binary `.pcap` file (Ethernet link
                          type 1) without any external libraries, handles little/
                          big-endian byte order, and prints decoded Ethernet II,
                          IPv4, TCP, and UDP header fields for every packet.
- Role of Current File  : Offline Binary PCAP Parser (PacketAnalysis.java) -
                          reads `sample_ethernet.pcap` or any classic Ethernet
                          `.pcap` capture saved from Wireshark.

================================================================================
B. IMPORTANT THEORY
================================================================================
1. Classic PCAP File Structure:
   - Global Header (24 bytes):
     - Magic Number (4B): `0xa1b2c3d4` (big-endian) or `0xd4c3b2a1` (little-
       endian); `0xa1b23c4d`/`0x4d3cb2a1` for nanosecond resolution.
     - Link-Layer Type at byte offset 20 (4B): `1` = `LINKTYPE_ETHERNET` (IEEE
       802.3 / Ethernet II).
   - Per-Packet Record Header (16 bytes):
     - Timestamp sec (4B), usec/nsec (4B), `incl_len` captured length at
       offset 8 (4B), `orig_len` (4B), followed immediately by `incl_len` raw
       packet bytes!
2. Network Header Formats (Always Big-Endian / Network Byte Order):
   - Ethernet II (14 bytes): Dst MAC `[0..5]`, Src MAC `[6..11]`, EtherType
     `[12..13]` (`0x0800` = IPv4).
   - IPv4 (`p = 14`, min 20 bytes):
     - Version (upper nibble of `b[p]`) = `4`, IHL (lower nibble `* 4`) >= 20.
     - Total Length (`p+2..p+3`), Flags+FragOffset (`p+6..p+7`), TTL (`p+8`),
       Protocol (`p+9`: `6` = TCP, `17` = UDP), Src IP (`p+12..p+15`), Dst IP
       (`p+16..p+19`).
   - TCP (`t = p + ihl`, min 20 bytes):
     - Src Port (`t..t+1`), Dst Port (`t+2..t+3`), 32-bit Seq (`t+4..t+7`),
       32-bit Ack (`t+8..t+11`), Data Offset (`(u(b,t+12) >> 4) * 4`),
       Flags (`t+13`), Payload = `len - tcpHeaderLen`.
   - UDP (`t = p + ihl`, 8 bytes):
     - Src Port (`t..t+1`), Dst Port (`t+2..t+3`), Length (`t+4..t+5`),
       Payload = `size - 8`.
3. Endianness Note:
   - PCAP file/record headers use the capturing machine's endianness (usually
     Little-Endian on x86/Windows/Linux, indicated by Magic Number), whereas
     Ethernet/IP/TCP/UDP network packet headers inside each frame are ALWAYS
     Big-Endian!

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Byte Helpers:
   - `u(b, i)` converts signed Java `byte` (`-128..127`) to unsigned `0..255`
     via `b[i] & 255`.
   - `word(b, i)` reads a big-endian 16-bit unsigned integer (`u(b,i)*256 + u(b,i+1)`).
   - `mac(b, i)` formats 6 bytes as `xx:xx:xx:xx:xx:xx`.
   - `ip(b, i)` converts 4 bytes via `InetAddress.getByAddress`.
2. Global PCAP Header Check (`main`):
   - Reads 24-byte `header`. Checks magic number to detect `LITTLE_ENDIAN` vs
     `BIG_ENDIAN`; rejects `.pcapng` (`Save as classic pcap, not pcapng`).
   - Verifies `h.getInt(20) == 1` (`Ethernet capture required`).
3. Packet Loop (`while (true)`):
   - Reads 16-byte record header (breaks cleanly at EOF `-1`).
   - Reads `size = getInt(8)` (`incl_len`, validated `0..16 MB`) bytes into
     `byte[] frame` and calls `parse(frame)`.
4. Protocol Parsing (`parse`):
   - Parses Ethernet II (14B); stops if `type != 0x0800` or IPv4 version `!= 4`.
   - Computes `ihl = (u(b,p) & 15) * 4`, `total`, `protocol`.
   - Skips fragmented IPv4 packets (`(word(b,p+6) & 0x3fff) != 0` checks MF flag
     + 13-bit fragment offset, ignoring DF bit `0x4000`).
   - Decodes TCP (`protocol == 6`) with `& 0xffffffffL` for unsigned 32-bit
     `seq`/`ACK`, or UDP (`protocol == 17`).
5. Hinglish Memory Tricks:
   - "PCAP file header 24 B -> har packet ke aage 16 B record header (offset 8
     pe packet length)!"
   - "Ethernet 14 B (`0x0800`=IPv4) -> IPv4 `IHL*4` (`6`=TCP, `17`=UDP) ->
     TCP `(t+12>>4)*4` / UDP `8` B!"
   - "Java mein `byte` signed hota hai, isliye hamesha `& 255` lagao!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Supports ONLY classic `.pcap` (NOT `.pcapng` — renaming `.pcapng` to
     `.pcap` will fail magic-number check).
   - Requires Link-Layer Type `1` (Ethernet II). Loopback captures (LinkType 0
     or 108 on `lo`/`Npcap Loopback`) throw `"Ethernet capture required"`; use
     a real wired/Wi-Fi capture or the included `sample_ethernet.pcap`.
   - Does not support 802.1Q VLAN tags (`0x8100`), IPv6 (`0x86dd`), IPv4
     fragment reassembly, or header checksum validation.
   - Prints raw TCP `seq`/`ACK` numbers (whereas Wireshark shows relative `0/1`
     by default).

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`). No external `.jar` or WinPcap/
   libpcap JNI libraries needed!
2. Open Terminal in `17_Packet_Analysis`:
   javac PacketAnalysis.java
3. Run on Included Synthetic Sample:
   java PacketAnalysis sample_ethernet.pcap
4. Run on Your Own Wireshark Capture:
   - Capture on a wired Ethernet (or Wi-Fi) adapter in Wireshark (e.g., during
     Exp 14 traffic across two PCs or normal browsing).
   - Stop capture -> File > Save As -> Save as type:
     `Wireshark/tcpdump/... - pcap` (classic `.pcap`, NOT `.pcapng`) as
     `my_capture.pcap` inside `17_Packet_Analysis`.
   - Run: `java PacketAnalysis my_capture.pcap`
5. How to Stop: Exits automatically after parsing all packets in the file.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Command-Line Argument:
1. args[0] = `sample_ethernet.pcap`
   Meaning: Path to classic binary `.pcap` file (Ethernet link type 1). The
   included `sample_ethernet.pcap` is a synthetic 2-packet capture (1 TCP + 1 UDP)
   whose reference output is also saved in `expected_output.txt`.

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE & `expected_output.txt`)
================================================================================
Command: `java PacketAnalysis sample_ethernet.pcap`

Packet 1
Ethernet: 02:00:00:00:00:01 -> 02:00:00:00:00:02, type=0x0800
IPv4: 192.0.2.1 -> 192.0.2.2, TTL=64, IHL=20, total=49, protocol=6
TCP: 40000 -> 5514, seq=1, ACK=1, flags=0x18, header=20, payload=9

Packet 2
Ethernet: 02:00:00:00:00:01 -> 02:00:00:00:00:02, type=0x0800
IPv4: 192.0.2.1 -> 192.0.2.2, TTL=64, IHL=20, total=37, protocol=17
UDP: 40001 -> 5524, length=17, payload=9

How to Verify Success:
- Output matches `expected_output.txt` exactly (`flags=0x18` = PSH+ACK,
  TCP payload = 49 - 20 - 20 = 9 B, UDP payload = 17 - 8 = 9 B).

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Opening `sample_ethernet.pcap` in Wireshark:
   - Double-click `sample_ethernet.pcap` (or File > Open in Wireshark) to
     compare Wireshark's Packet Details pane field-by-field against
     `PacketAnalysis.java` output!
   - Note: Disable "Relative sequence numbers" under Edit > Preferences >
     Protocols > TCP to compare raw TCP `seq`/`ACK` numbers directly.
2. Saving New Captures for This Program:
   - Capture on physical Ethernet adapter (not Loopback), then File > Save As
     and explicitly choose classic `.pcap` format (NOT `.pcapng`).

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. What is the difference between `.pcap` and `.pcapng`?
A1. `.pcap` is the classic single-section binary format (24B global header);
    `.pcapng` is Next Generation block-based format supporting multi-interface
    captures and metadata. Our parser supports classic `.pcap` only.
Q2. Why do we check `magic == 0xd4c3b2a1` in `PacketAnalysis.java`?
A2. Magic number identifies classic PCAP format and tells whether the 24B/16B
    PCAP headers are little-endian (`0xd4c3b2a1`) or big-endian (`0xa1b2c3d4`).
Q3. Why is `& 255` needed in `u(byte[] b, int i)`?
A3. Java `byte` is signed (`-128` to `+127`); `& 255` converts it to an
    unsigned integer (`0` to `255`) so arithmetic/bitshifts work accurately.
Q4. What does `IHL` mean in IPv4 and why multiply by `4`?
A4. Internet Header Length: counts the number of 32-bit (4-byte) words in the
    IPv4 header (`IHL = 5` -> `5 * 4 = 20` bytes minimum).
Q5. In `sample_ethernet.pcap`, what does `flags=0x18` mean in TCP?
A5. `0x18` = `0x10` (ACK) + `0x08` (PSH), meaning `[PSH, ACK]`.
Q6. Why does `(word(b, p + 6) & 0x3fff) != 0` skip fragmented packets without
    skipping packets with Don't Fragment (DF) set?
A6. DF is bit 14 (`0x4000`); `0x3fff` masks only bit 13 (MF = `0x2000`) and the
    13-bit Fragment Offset (`0x1fff`).
Q7. Why do we mask TCP `seq` with `& 0xffffffffL`?
A7. TCP sequence numbers are unsigned 32-bit integers (`0` to `4,294,967,295`);
    Java `int` is signed, so masking into a `long` prevents negative numbers!
Q8. What does `h.getInt(20) != 1` check?
A8. Byte offset 20 of the 24-byte PCAP header holds the Link-Layer Type; `1`
    ensures the frames start with a standard Ethernet II header.
Q9. Why is Ethernet source MAC at offset `6` and destination MAC at offset `0`?
A9. Ethernet II format places 6-byte Destination MAC first (`0..5`), then
    6-byte Source MAC (`6..11`), then 2-byte EtherType (`12..13`).
Q10. How is TCP payload length calculated here?
A10. `len = IPv4_total - IPv4_IHL`, and `payload = len - TCP_header_len`.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `IOException: Save as classic pcap, not pcapng`:
   - Re-save the capture in Wireshark using File > Save As > `Wireshark/... -
     pcap` (do NOT just rename `.pcapng` to `.pcap`).
2. `IOException: Ethernet capture required`:
   - You captured on Loopback (`lo`/`Npcap Loopback`) which doesn't use LinkType
     1. Capture on a wired Ethernet adapter or test with `sample_ethernet.pcap`.
3. `ArrayIndexOutOfBoundsException`: Forgot `<pcap_file>` argument; run
   `java PacketAnalysis sample_ethernet.pcap`.
4. `FileNotFoundException`: Verify `.pcap` file is in `17_Packet_Analysis`.
================================================================================
*/
