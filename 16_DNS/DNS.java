import java.net.*;
import java.util.Scanner;

// DNS: A/AAAA = hostname to IP; PTR = IP to hostname, if available.
// Java uses the system resolver (hosts file/cache may answer without DNS traffic).
public class DNS {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        System.out.print("1. Forward lookup  2. Reverse lookup: ");
        int choice = Integer.parseInt(sc.nextLine().trim());
        System.out.print("Enter hostname or IP: ");
        String input = sc.nextLine().trim();
        try {
            if (choice == 1) {
                for (InetAddress a : InetAddress.getAllByName(input))
                    System.out.println("IP: " + a.getHostAddress());
            } else if (choice == 2) {
                InetAddress a = InetAddress.getByName(input);
                String name = a.getCanonicalHostName();
                if (name.equals(a.getHostAddress())) System.out.println("No hostname found");
                else System.out.println("Hostname: " + name);
            }
        } catch (UnknownHostException e) { System.out.println("Lookup failed"); }
    }
}

javac DNS.java
java DNS
google.com

/*
================================================================================
A. EXPERIMENT DETAILS
================================================================================
- Experiment No. & Name : Experiment 16 - DNS Lookup (Forward & Reverse)
- Aim                   : Write a program for DNS lookup such that given a
                          domain/hostname it returns its IP address(es), and
                          given an IP address it returns the hostname.
- Purpose of Program    : Uses Java's `InetAddress` API to perform interactive
                          Forward DNS Lookup (hostname -> IPv4/IPv6) and Reverse
                          DNS Lookup (IP -> canonical hostname / PTR record).
- Role of Current File  : Standalone DNS lookup utility (DNS.java).

================================================================================
B. IMPORTANT THEORY
================================================================================
1. DNS (Domain Name System): Hierarchical, distributed naming database that
   translates human-readable domain names (e.g., `example.com`) into IP
   addresses (e.g., `93.184.216.34`) and vice versa.
2. Relevant OSI Layer: Layer 7 - Application Layer.
3. Ports & Transport Protocols:
   - Port `53` over **UDP** for standard short queries/responses.
   - Port `53` over **TCP** for large responses (> 512 B without EDNS0) and DNS
     zone transfers.
4. Important DNS Record Types:
   - `A`     : Hostname -> 32-bit IPv4 address.
   - `AAAA`  : Hostname -> 128-bit IPv6 address.
   - `PTR`   : Reverse lookup (IP -> hostname, via `.in-addr.arpa` / `.ip6.arpa`).
   - `CNAME` : Canonical Name (alias to another domain).
   - `MX`    : Mail Exchange server; `NS` = Authoritative Name Server.
5. Note on URL vs Hostname:
   - DNS resolves HOSTNAMES (`example.com`), NOT full URLs (`https://example.com/path`).
   - Reverse lookup returns a hostname (PTR record), NOT a full `http://` URL.

================================================================================
C. CODE LOGIC (STEP-BY-STEP)
================================================================================
1. Interactive Menu:
   - Prompts `"1. Forward lookup  2. Reverse lookup: "` and parses `choice`.
   - Prompts `"Enter hostname or IP: "` and reads `input`.
2. Forward Lookup (`choice == 1`):
   - Calls `InetAddress.getAllByName(input)` which returns all `A` and `AAAA`
     addresses associated with the hostname.
   - Prints `"IP: " + a.getHostAddress()` for each returned `InetAddress`.
3. Reverse Lookup (`choice == 2`):
   - Calls `InetAddress.getByName(input)` (creates an `InetAddress` from the IP),
     then `a.getCanonicalHostName()` (queries PTR record / hosts file).
   - If `name.equals(a.getHostAddress())` (no PTR found, Java returns the raw
     IP string back), prints `"No hostname found"`; else prints `"Hostname: " + name`.
4. Error Handling:
   - Catches `UnknownHostException` and prints `"Lookup failed"`.
5. Hinglish Memory Tricks:
   - "Forward (1): Name -> IP (`getAllByName`, A/AAAA record)."
   - "Reverse (2): IP -> Name (`getCanonicalHostName`, PTR record)."
   - "`https://` mat daalna, sirf hostname (`example.com` ya `localhost`) daalo!"
6. Known Bugs / Limitations (Not Modified per Lab Rules):
   - Entering a `choice` other than `1` or `2` (e.g., `3`) exits silently without
     printing any message; non-numeric input throws `NumberFormatException`.
   - Uses OS resolver (hosts file + DNS cache), so `localhost` / `127.0.0.1`
     or cached domains resolve locally without generating DNS wire packets.
   - Reverse lookup returns hostname only (not a `http://` URL), and many
     public/cloud IPs have no PTR record or return a CDN hostname instead of
     the website name.

================================================================================
D. RUNNING INSTRUCTIONS (VS CODE INTEGRATED TERMINAL)
================================================================================
1. Prerequisites: Java JDK (`javac`, `java`).
2. Open Terminal in `16_DNS`:
   javac DNS.java
3. Run Command:
   java DNS
4. Re-run `java DNS` separately for Forward (1) and Reverse (2) lookups.
5. How to Stop: Exits automatically after printing the lookup result.

================================================================================
E. SAMPLE INPUT AND MEANING
================================================================================
Case 1 - Forward Lookup (Offline / Localhost):
1. 1. Forward lookup  2. Reverse lookup: 1
   Meaning: Select Forward DNS lookup (hostname -> IP).
2. Enter hostname or IP: localhost
   Meaning: Local loopback hostname (works even without Internet).

Case 2 - Forward Lookup (Online Domain, requires Internet/DNS):
1. Choice: 1
2. Enter hostname or IP: example.com
   Meaning: Domain name without `https://` or `/path`.

Case 3 - Reverse Lookup (Offline / Localhost or Public IP with PTR):
1. Choice: 2
2. Enter hostname or IP: 127.0.0.1
   Meaning: Loopback IPv4 address (or e.g. `8.8.8.8` -> `dns.google` online).

================================================================================
F. EXPECTED OUTPUT (MATCHING ACTUAL CODE)
================================================================================
Case 1 (Offline Forward `localhost`):
1. Forward lookup  2. Reverse lookup: 1
Enter hostname or IP: localhost
IP: 127.0.0.1
IP: 0:0:0:0:0:0:0:1

Case 3 (Offline Reverse `127.0.0.1` — depends on OS hosts/resolver):
1. Forward lookup  2. Reverse lookup: 2
Enter hostname or IP: 127.0.0.1
Hostname: localhost
(Note: On some Windows/Linux setups without a hosts/PTR entry for 127.0.0.1,
 it may print the machine hostname or `No hostname found`.)

Case 4 (Online Reverse `8.8.8.8` with Internet):
1. Forward lookup  2. Reverse lookup: 2
Enter hostname or IP: 8.8.8.8
Hostname: dns.google

How to Verify Success:
- Choice `1` outputs valid IPv4/IPv6 addresses for `localhost` or domain;
  Choice `2` outputs the canonical hostname (or `No hostname found` if no PTR
  exists).

================================================================================
G. WIRESHARK INSTRUCTIONS
================================================================================
1. Interface: Active Wi-Fi or Ethernet interface (NOT Loopback, unless using a
   local DNS server; `localhost`/`127.0.0.1` uses the OS hosts file and sends
   ZERO DNS packets!).
2. Capture Timing: Start capture BEFORE running `java DNS` with a real uncached
   domain (e.g., `example.com`) or `8.8.8.8`.
3. Display Filter: `dns` (or `udp.port == 53 || tcp.port == 53`)
4. Observe:
   - Standard query (`A` / `AAAA` for forward, `PTR` `8.8.8.8.in-addr.arpa` for
     reverse) to your configured DNS server on UDP port `53`.
   - Standard query response containing Answer RRs and TTL.

================================================================================
H. IMPORTANT CVV (VIVA) QUESTIONS AND ANSWERS
================================================================================
Q1. Which port and transport protocol does DNS use?
A1. Port 53: UDP for standard queries/responses, TCP for zone transfers or
    responses exceeding UDP limits.
Q2. What is the difference between Forward and Reverse DNS lookup?
A2. Forward resolves Hostname -> IP (`A`/`AAAA` record); Reverse resolves
    IP -> Hostname (`PTR` record).
Q3. Why does `DNS.java` use `InetAddress.getAllByName()` for forward lookup?
A3. A single domain can map to multiple IPv4 (`A`) and IPv6 (`AAAA`) addresses
    (e.g., for load balancing or dual-stack).
Q4. Why might `localhost` not appear in Wireshark with `dns` filter?
A4. The OS resolves `localhost` via the local `hosts` file or cache without
    sending any DNS packet over the network.
Q5. What is a `PTR` record and what special domain does IPv4 reverse DNS use?
A5. Pointer record; IPv4 reverse lookups query reversed octets under
    `in-addr.arpa` (e.g., `1.0.0.127.in-addr.arpa`).
Q6. Why does `getCanonicalHostName()` sometimes return `"No hostname found"`?
A6. When no PTR record exists for that IP, `getCanonicalHostName()` returns the
    original IP string, which our code detects with `name.equals(a.getHostAddress())`.
Q7. What happens if you type `https://google.com` instead of `google.com`?
A7. `UnknownHostException` is thrown (`Lookup failed`) because `https://` is a
    URL scheme, not part of the DNS hostname.
Q8. Explain Recursive vs Iterative DNS query.
A8. In recursive query, the local DNS resolver handles all steps to return the
    final answer; in iterative query, each server returns a referral to the
    next authoritative server down the hierarchy.

================================================================================
I. COMMON ERRORS AND SOLUTIONS
================================================================================
1. `Lookup failed` for `https://example.com`: Remove `https://` and any trailing
   `/path`; enter only `example.com`.
2. `Lookup failed` on external domain: No Internet/DNS connectivity; test offline
   with `localhost` (choice 1) and `127.0.0.1` (choice 2).
3. `NumberFormatException`: Enter `1` or `2` at the first prompt before typing
   the hostname/IP.
4. No DNS packets visible in Wireshark: Domain was cached or resolved via
   `hosts` file (`localhost`), or you captured on Loopback instead of Wi-Fi/
   Ethernet. Flush OS DNS cache (`ipconfig /flushdns`) and test a fresh domain.
================================================================================
*/
