import java.io.*;
import java.net.*;

public class UDP_Client {

    public static void main(String[] args)
            throws Exception {

        DatagramSocket socket =
                new DatagramSocket();

        InetAddress serverAddress =
                InetAddress.getByName("localhost");

        int serverPort = 3333;

        BufferedReader br =
                new BufferedReader(
                        new InputStreamReader(System.in)
                );

        System.out.println(
                "UDP Client started."
        );

        while (true) {

            System.out.println(
                    "\n========== UDP MENU =========="
            );

            System.out.println(
                    "1. Say Hello"
            );

            System.out.println(
                    "2. Text File Transfer"
            );

            System.out.println(
                    "3. Arithmetic Calculator"
            );

            System.out.println(
                    "4. Trigonometric Calculator"
            );

            System.out.println(
                    "5. Exit"
            );

            System.out.print(
                    "Enter your choice: "
            );

            int choice =
                    Integer.parseInt(
                            br.readLine()
                    );

            /*
             * Send menu choice to server.
             */
            send(
                    socket,
                    serverAddress,
                    serverPort,
                    "CHOICE:" + choice
            );

            /*
             * ==========================================
             * 1. SAY HELLO
             * ==========================================
             */

            if (choice == 1) {

                System.out.print(
                        "Enter message: "
                );

                String message =
                        br.readLine();

                send(
                        socket,
                        serverAddress,
                        serverPort,
                        "HELLO:" + message
                );

                String response =
                        receive(socket);

                System.out.println(
                        "Server: " +
                                response
                );
            }

            /*
             * ==========================================
             * 2. TEXT FILE TRANSFER
             * ==========================================
             */

            else if (choice == 2) {

                System.out.print(
                        "Enter text file path: "
                );

                String filePath =
                        br.readLine();

                File file =
                        new File(filePath);

                if (!file.exists()) {

                    System.out.println(
                            "File does not exist."
                    );

                    send(
                            socket,
                            serverAddress,
                            serverPort,
                            "FILE_ERROR"
                    );

                    continue;
                }

                if (!file.isFile()) {

                    System.out.println(
                            "Path is not a file."
                    );

                    send(
                            socket,
                            serverAddress,
                            serverPort,
                            "FILE_ERROR"
                    );

                    continue;
                }

                /*
                 * Check file extension.
                 * Only .txt files are allowed.
                 */
                if (!file.getName().toLowerCase().endsWith(".txt")) {

                    System.out.println(
                            "Error: Only .txt files are allowed."
                    );

                    send(
                            socket,
                            serverAddress,
                            serverPort,
                            "FILE_ERROR"
                    );

                    continue;
                }

                /*
                 * Send file name first.
                 */
                send(
                        socket,
                        serverAddress,
                        serverPort,
                        "FILE_NAME:" + file.getName()
                );

                /*
                 * Send file size.
                 */
                send(
                        socket,
                        serverAddress,
                        serverPort,
                        "FILE_SIZE:" + file.length()
                );

                /*
                 * Send file contents.
                 *
                 * UDP has a packet size limitation, so
                 * the file is divided into chunks.
                 */

                FileInputStream fileIn =
                        new FileInputStream(file);

                byte[] buffer =
                        new byte[4096];

                int bytesRead;

                System.out.println(
                        "Sending file..."
                );

                while ((bytesRead =
                        fileIn.read(buffer)) != -1) {

                    DatagramPacket packet =
                            new DatagramPacket(
                                    buffer,
                                    bytesRead,
                                    serverAddress,
                                    serverPort
                            );

                    socket.send(packet);
                }

                fileIn.close();

                /*
                 * Tell server that file transfer
                 * has completed.
                 */

                send(
                        socket,
                        serverAddress,
                        serverPort,
                        "FILE_END"
                );

                String response =
                        receive(socket);

                System.out.println(
                        "Server: " +
                                response
                );
            }
            /*
             * ==========================================
             * 3. ARITHMETIC CALCULATOR
             * ==========================================
             */

            else if (choice == 3) {

                System.out.print(
                        "Enter first number: "
                );

                double num1 =
                        Double.parseDouble(
                                br.readLine()
                        );

                System.out.print(
                        "Enter operator (+, -, *, /, %): "
                );

                String operator =
                        br.readLine();

                System.out.print(
                        "Enter second number: "
                );

                double num2 =
                        Double.parseDouble(
                                br.readLine()
                        );

                String request =
                        "ARITHMETIC:"
                                + num1
                                + ":"
                                + operator
                                + ":"
                                + num2;

                send(
                        socket,
                        serverAddress,
                        serverPort,
                        request
                );

                String result =
                        receive(socket);

                System.out.println(
                        "Server: " +
                                result
                );
            }

            /*
             * ==========================================
             * 4. TRIGONOMETRIC CALCULATOR
             * ==========================================
             */

            else if (choice == 4) {

                System.out.println(
                        "\nTrigonometric Operations:"
                );

                System.out.println(
                        "sin"
                );

                System.out.println(
                        "cos"
                );

                System.out.println(
                        "tan"
                );

                System.out.print(
                        "Enter operation: "
                );

                String operation =
                        br.readLine()
                                .toLowerCase();

                System.out.print(
                        "Enter angle in degrees: "
                );

                double angle =
                        Double.parseDouble(
                                br.readLine()
                        );

                String request =
                        "TRIG:"
                                + operation
                                + ":"
                                + angle;

                send(
                        socket,
                        serverAddress,
                        serverPort,
                        request
                );

                String result =
                        receive(socket);

                System.out.println(
                        "Server: " +
                                result
                );
            }

            /*
             * ==========================================
             * EXIT
             * ==========================================
             */

            else if (choice == 5) {

                System.out.println(
                        "Closing client..."
                );

                send(
                        socket,
                        serverAddress,
                        serverPort,
                        "EXIT"
                );

                break;
            }

            else {

                String response =
                        receive(socket);

                System.out.println(
                        "Server: " +
                                response
                );
            }
        }

        socket.close();
    }

    /*
     * ==========================================
     * SEND UDP MESSAGE
     * ==========================================
     */

    static void send(
            DatagramSocket socket,
            InetAddress address,
            int port,
            String message
    ) throws Exception {

        byte[] data =
                message.getBytes();

        DatagramPacket packet =
                new DatagramPacket(
                        data,
                        data.length,
                        address,
                        port
                );

        socket.send(packet);
    }

    /*
     * ==========================================
     * RECEIVE UDP MESSAGE
     * ==========================================
     */

    static String receive(
            DatagramSocket socket
    ) throws Exception {

        byte[] buffer =
                new byte[65535];

        DatagramPacket packet =
                new DatagramPacket(
                        buffer,
                        buffer.length
                );

        socket.receive(packet);

        return new String(
                packet.getData(),
                0,
                packet.getLength()
        );
    }
}