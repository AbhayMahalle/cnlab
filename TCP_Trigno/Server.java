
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

        while (in.hasNextLine()) {

            String msg = in.nextLine();

            if (msg.equals("exit"))
                break;

            String[] p = msg.split("\\s+");

            try {
                double angle = Double.parseDouble(p[1]);
                double rad = Math.toRadians(angle);
                double result;

                switch (p[0]) {

                    case "sin":
                        result = Math.sin(rad);
                        break;

                    case "cos":
                        result = Math.cos(rad);
                        break;

                    case "tan":
                        if (Math.abs(Math.cos(rad)) < 1e-10) {
                            out.println("Tan undefined");
                            continue;
                        }
                        result = Math.tan(rad);
                        break;

                    default:
                        out.println("Invalid operation");
                        continue;
                }

                out.println("Result: " + result);
                System.out.println(msg + " = " + result);

            } catch (Exception e) {
                out.println("Invalid input");
            }
        }

        s.close();
        ss.close();
    }
}
