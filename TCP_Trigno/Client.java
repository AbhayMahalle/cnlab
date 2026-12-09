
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

        System.out.println("1. sin");
        System.out.println("2. cos");
        System.out.println("3. tan");
        System.out.println("Enter: sin 30 or cos 60");

        while (true) {

            System.out.print("Enter operation: ");
            String msg = sc.nextLine().trim();

            out.println(msg);

            if (msg.equals("exit"))
                break;

            System.out.println(in.nextLine());
        }

        s.close();
    }
}
