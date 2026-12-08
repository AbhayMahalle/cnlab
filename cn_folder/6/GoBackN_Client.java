import java.net.*;
import java.util.Scanner;

public class GoBackN_Client {
    static DatagramSocket s;
    static InetAddress host;

    public static void main(String[] a) throws Exception {
        Scanner in = new Scanner(System.in);
        System.out.print("Enter number of sequence-number bits: ");
        int bits = Integer.parseInt(in.nextLine().trim());
        System.out.print("Enter total number of frames: ");
        int total = Integer.parseInt(in.nextLine().trim());
        if (bits < 1 || bits > 10 || total < 1) { System.out.println("Bits must be 1-10 and frames >= 1."); return; }
        int space = 1 << bits, win = space - 1;
        System.out.println("\nSequence space: " + space + "\nWindow size: " + win + "\nTotal frames: " + total + "\n");

        s = new DatagramSocket();
        s.setSoTimeout(120_000);                       // long, receiver types yes/no by hand
        host = InetAddress.getByName("localhost");
        send("START:" + bits + ":" + total);
        if (!"READY".equals(recv())) { System.out.println("Receiver did not become ready."); return; }

        int base = 1;                                  // oldest unacked frame
        int next = Math.min(win, total) + 1;           // next never-sent frame
        System.out.println("Sending initial batch: frames 1-" + (next - 1));
        sendBatch(1, next - 1, space);

        while (base <= total) {
            String r;
            try { r = recv(); }
            catch (SocketTimeoutException e) { System.out.println("ACK timeout for frame " + base + "."); r = "NACK:" + base; }

            if (r.equals("NACK:" + base)) {            // Go-Back-N: resend from base, one full window
                int end = Math.min(total, base + win - 1);
                System.out.println("ACK " + base + " failed. Go back to frame " + base + ", retransmitting " + base + "-" + end + ".\n");
                sendBatch(base, end, space);
                next = end + 1;
                continue;
            }
            if (!r.startsWith("ACK:")) continue;
            int ack = Integer.parseInt(r.substring(4).trim());
            if (ack < base) continue;                  // stale/duplicate ACK

            System.out.println("Sender received ACK " + ack + ".");
            base = ack + 1;

            if (next <= total) {                       // every ACK slides a full window -> send next batch
                int end = Math.min(total, next + win - 1);
                System.out.println("Window slides. Sending next batch " + next + "-" + end);
                sendBatch(next, end, space);
                next = end + 1;
            } else if (base <= total) send("BATCH_END"); // nothing new, just ask for next ACK
        }
        send("END");
        System.out.println("\nAll " + total + " frames have been acknowledged.\n========== SENDER DONE ==========");
    }

    static void sendBatch(int from, int to, int space) throws Exception {
        for (int f = from; f <= to; f++) {
            int seq = (f - 1) % space, bit = f % 2;
            send("DATA:" + f + ":" + seq + ":" + bit);
            System.out.println("Sent frame " + f + " | Sequence No: " + seq + " | Data Bit: " + bit);
        }
        send("BATCH_END");
        System.out.println("Batch sent.\n");
    }

    static void send(String m) throws Exception {
        byte[] d = m.getBytes();
        s.send(new DatagramPacket(d, d.length, host, 3333));
    }

    static String recv() throws Exception {
        DatagramPacket p = new DatagramPacket(new byte[2048], 2048);
        s.receive(p);
        return new String(p.getData(), 0, p.getLength()).trim();
    }
}