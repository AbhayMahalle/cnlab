import java.io.*;
import java.net.*;

public class UDP_Server {

    static InetAddress clientAddress;
    static int clientPort;

    public static void main(String[] args)
            throws Exception {

        DatagramSocket socket =
                new DatagramSocket(3333);

        System.out.println(
                "Server started..."
        );

        System.out.println(
                "Waiting for client..."
        );

        while (true) {

            DatagramPacket choicePacket =
                    receivePacket(socket);

            String choiceMessage =
                    getMessage(choicePacket);

            clientAddress =
                    choicePacket.getAddress();

            clientPort =
                    choicePacket.getPort();

            if (!choiceMessage.startsWith("CHOICE:")) {
                continue;
            }

            int choice =
                    Integer.parseInt(
                            choiceMessage.substring(7)
                    );

            /*
             * ==========================================
             * 1. SAY HELLO
             * ==========================================
             */

            if (choice == 1) {

                DatagramPacket packet =
                        receivePacket(socket);

                String message =
                        getMessage(packet);

                if (message.startsWith("HELLO:")) {

                    String clientMessage =
                            message.substring(6);

                    System.out.println(
                            "Client: "
                                    + clientMessage
                    );

                    send(
                            socket,
                            packet.getAddress(),
                            packet.getPort(),
                            "Hello Client! Nice to connect."
                    );
                }
            }

            /*
             * ==========================================
             * 2. TEXT FILE TRANSFER
             * ==========================================
             */

            else if (choice == 2) {

                DatagramPacket namePacket =
                        receivePacket(socket);

                String fileNameMessage =
                        getMessage(namePacket);

                if (fileNameMessage.equals("FILE_ERROR")) {

                    System.out.println(
                            "Client did not send a file."
                    );

                    continue;
                }

                String fileName =
                        fileNameMessage.substring(10);

                // Check file extension
                if (!fileName.toLowerCase().endsWith(".txt")) {

                    System.out.println(
                            "Error: Only .txt files are allowed."
                    );

                    // Tell client that file type is invalid
                    send(
                            socket,
                            namePacket.getAddress(),
                            namePacket.getPort(),
                            "ERROR: Only .txt files are allowed."
                    );

                    // Do not receive the file
                    continue;
                }

                // Receive file size only if file is .txt
                DatagramPacket sizePacket =
                        receivePacket(socket);

                String fileSizeMessage =
                        getMessage(sizePacket);

                long fileSize =
                        Long.parseLong(
                                fileSizeMessage.substring(10)
                        );

                System.out.println(
                        "\nReceiving file: "
                                + fileName
                );

                System.out.println(
                        "File size: "
                                + fileSize
                );

                FileOutputStream fileOut =
                        new FileOutputStream(
                                "received_" + fileName
                        );

                long receivedBytes = 0;

                while (receivedBytes < fileSize) {

                    DatagramPacket filePacket =
                            receivePacket(socket);

                    int bytesRead =
                            filePacket.getLength();

                    fileOut.write(
                            filePacket.getData(),
                            0,
                            bytesRead
                    );

                    receivedBytes += bytesRead;
                }

                DatagramPacket endPacket =
                        receivePacket(socket);

                fileOut.close();

                System.out.println(
                        "File received successfully."
                );

                send(
                        socket,
                        endPacket.getAddress(),
                        endPacket.getPort(),
                        "File received successfully."
                );
            }
            /*
             * ==========================================
             * 3. ARITHMETIC CALCULATOR
             * ==========================================
             */

            else if (choice == 3) {

                DatagramPacket packet =
                        receivePacket(socket);

                String request =
                        getMessage(packet);

                String[] parts =
                        request.split(":");

                if (parts.length != 4) {

                    send(
                            socket,
                            packet.getAddress(),
                            packet.getPort(),
                            "Invalid arithmetic request."
                    );

                    continue;
                }

                double num1 =
                        Double.parseDouble(parts[1]);

                String operator =
                        parts[2];

                double num2 =
                        Double.parseDouble(parts[3]);

                System.out.println(
                        "Server received arithmetic calculation:"
                );

                System.out.println(
                        num1
                                + " "
                                + operator
                                + " "
                                + num2
                );

                double result = 0;

                boolean valid = true;

                switch (operator) {

                    case "+":
                        result = num1 + num2;
                        break;

                    case "-":
                        result = num1 - num2;
                        break;

                    case "*":
                        result = num1 * num2;
                        break;

                    case "/":

                        if (num2 == 0) {

                            send(
                                    socket,
                                    packet.getAddress(),
                                    packet.getPort(),
                                    "Error: Division by zero."
                            );

                            valid = false;

                        } else {

                            result = num1 / num2;
                        }

                        break;

                    case "%":

                        if (num2 == 0) {

                            send(
                                    socket,
                                    packet.getAddress(),
                                    packet.getPort(),
                                    "Error: Modulo by zero."
                            );

                            valid = false;

                        } else {

                            result = num1 % num2;
                        }

                        break;

                    default:

                        send(
                                socket,
                                packet.getAddress(),
                                packet.getPort(),
                                "Invalid operator."
                        );

                        valid = false;
                }

                if (valid) {

                    send(
                            socket,
                            packet.getAddress(),
                            packet.getPort(),
                            "Result = " + result
                    );
                }
            }

            /*
             * ==========================================
             * 4. TRIGONOMETRIC CALCULATOR
             * ==========================================
             */

            else if (choice == 4) {

                DatagramPacket packet =
                        receivePacket(socket);

                String request =
                        getMessage(packet);

                String[] parts =
                        request.split(":");

                if (parts.length != 3) {

                    send(
                            socket,
                            packet.getAddress(),
                            packet.getPort(),
                            "Invalid trigonometric request."
                    );

                    continue;
                }

                String operation =
                        parts[1];

                double angle =
                        Double.parseDouble(parts[2]);

                System.out.println(
                        "Client requested trigonometric calculation:"
                );

                System.out.println(
                        operation
                                + "("
                                + angle
                                + ")"
                );

                double radians =
                        Math.toRadians(angle);

                double result = 0;

                boolean valid = true;

                switch (operation) {

                    case "sin":

                        result =
                                Math.sin(radians);

                        break;

                    case "cos":

                        result =
                                Math.cos(radians);

                        break;

                    case "tan":

                        if (
                                Math.abs(
                                        Math.cos(radians)
                                ) < 1e-10
                        ) {

                            send(
                                    socket,
                                    packet.getAddress(),
                                    packet.getPort(),
                                    "Error: tan is undefined for this angle."
                            );

                            valid = false;

                        } else {

                            result =
                                    Math.tan(radians);
                        }

                        break;

                    default:

                        send(
                                socket,
                                packet.getAddress(),
                                packet.getPort(),
                                "Invalid trigonometric operation."
                        );

                        valid = false;
                }

                if (valid) {

                    send(
                            socket,
                            packet.getAddress(),
                            packet.getPort(),
                            "Result = " + result
                    );
                }
            }

            /*
             * ==========================================
             * EXIT
             * ==========================================
             */

            else if (choice == 5) {

                System.out.println(
                        "Client disconnected."
                );

                break;
            }

            else {

                send(
                        socket,
                        clientAddress,
                        clientPort,
                        "Invalid choice."
                );
            }
        }

        socket.close();
    }

    /*
     * ==========================================
     * RECEIVE PACKET
     * ==========================================
     */

    static DatagramPacket receivePacket(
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

        return packet;
    }

    /*
     * ==========================================
     * GET MESSAGE
     * ==========================================
     */

    static String getMessage(
            DatagramPacket packet
    ) {

        return new String(
                packet.getData(),
                0,
                packet.getLength()
        );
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
}