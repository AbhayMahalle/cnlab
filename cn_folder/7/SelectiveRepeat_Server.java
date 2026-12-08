import java.net.*;
import java.util.*;

public class SelectiveRepeat_Server {
    static DatagramSocket s;
    static InetAddress addr;
    static int port;

    public static void main(String[] a) throws Exception {
        s = new DatagramSocket(3334);
        Scanner in = new Scanner(System.in);
        Set<Integer> got = new TreeSet<>();            // buffered frames (kept even if out of order)
        int space = 0, total = 0, win = 0, ack = 1;    // ack = sender's current base
        System.out.println("Selective Repeat receiver listening on UDP port 3334...");

        while (true) {
            DatagramPacket p = new DatagramPacket(new byte[2048], 2048);
            s.receive(p);
            String[] f = new String(p.getData(), 0, p.getLength()).trim().split(":");

            if (f[0].equals("START")) {
                space = 1 << Integer.parseInt(f[1]);
                win = space - 1;
                total = Integer.parseInt(f[2]);
                ack = 1;
                got.clear();
                addr = p.getAddress();
                port = p.getPort();
                send("READY");
                System.out.println("\nClient connected. Sequence space: " + space + ", window size: " + win + ", total frames: " + total + "\n");
            } else if (addr == null) {
                continue;
            } else if (f[0].equals("END")) {
                System.out.println("\n========== RECEIVER DONE ==========\nTotal unique frames received: " + got.size() + " / " + total);
                System.out.println(got.size() == total ? "All frames received successfully." : "Some frames are still missing.");
                break;
            } else if (f[0].equals("DATA")) {
                int frame = Integer.parseInt(f[1]);
                boolean isNew = got.add(frame);
                System.out.println("Received frame " + frame + " | Sequence No: " + f[2] + " | Data Bit: " + f[3]
                        + (isNew ? "" : "  (duplicate - retransmission)"));
            } else if (f[0].equals("BATCH_END") && ack <= total) {
                System.out.println("\nCurrent window: " + ack + "-" + Math.min(total, ack + win - 1));
                if (!got.contains(ack)) {              // can't ACK a frame that never arrived
                    send("NACK:" + ack);
                    System.out.println("Frame " + ack + " not received. NACK " + ack + " sent.\n");
                    continue;
                }
                System.out.print("Send ACK " + ack + "? (yes/no): ");
                if (in.nextLine().trim().matches("(?i)y|yes")) {
                    send("ACK:" + ack);
                    System.out.println("ACK " + ack + " sent.\n");
                    ack++;
                } else {
                    send("NACK:" + ack);
                    System.out.println("ACK " + ack + " not sent; sender will retransmit only frame " + ack + ".\n");
                }
            }
        }
    }

    static void send(String m) throws Exception {
        byte[] d = m.getBytes();
        s.send(new DatagramPacket(d, d.length, addr, port));
    }
}