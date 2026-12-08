import java.net.*;
import java.util.*;

public class GoBackN_Server {
    static DatagramSocket s;
    static InetAddress addr;
    static int port;

    public static void main(String[] a) throws Exception {
        s = new DatagramSocket(3333);
        Scanner in = new Scanner(System.in);

        int space = 0, total = 0, win = 0, ack = 1,expected = 1;    // ack = sender's current base
        System.out.println("Go-Back-N receiver listening on UDP port 3333...");
        while (true) {
            DatagramPacket p = new DatagramPacket(new byte[2048], 2048);
            s.receive(p);
            String[] f = new String(p.getData(), 0, p.getLength()).trim().split(":");

            if (f[0].equals("START")) {
                space = 1 << Integer.parseInt(f[1]);
                win = space - 1;
                total = Integer.parseInt(f[2]);
                ack = 1;

                addr = p.getAddress();
                port = p.getPort();
                send("READY");
                System.out.println("\nClient connected. Sequence space: " + space + ", window size: " + win + ", total frames: " + total + "\n");
            } else if (addr == null) {
                continue;
            } else if (f[0].equals("END")) {
                System.out.println("\n========== RECEIVER DONE ==========\nTotal frames received in order: " + (expected - 1) + " / " + total);
                System.out.println(expected - 1 == total ? "All frames received successfully." : "Some frames are still missing.");
                break;
            }  else if (f[0].equals("DATA")) {
                int frame = Integer.parseInt(f[1]);
                String info = "frame " + frame + " | Sequence No: " + f[2] + " | Data Bit: " + f[3];
                if (frame == expected) { System.out.println("Received " + info); expected++; }
                else if (frame < expected) System.out.println("Discarded " + info + "  (duplicate - already received)");
                else System.out.println("Discarded " + info + "  (out of order, expecting " + expected + ")");
            } else if (f[0].equals("BATCH_END") && ack <= total) {
                System.out.println("\nCurrent window: " + ack + "-" + Math.min(total, ack + win - 1));
                if (ack>= expected) {              // can't ACK a frame that never arrived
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
                    System.out.println("ACK " + ack + " not sent; sender will go back and retransmit from frame " + ack + ".\n");
                    expected = ack;
                }
            }
        }
    }
    static void send(String m) throws Exception {
        byte[] d = m.getBytes();
        s.send(new DatagramPacket(d, d.length, addr, port));
    }
}