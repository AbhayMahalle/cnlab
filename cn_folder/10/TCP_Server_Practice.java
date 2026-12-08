package org.example;


import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class TCP_Server_Practice {

    public static void main(String[] args) throws IOException {
        ServerSocket sc = new ServerSocket(3333);

        System.out.println("Server ready");

        Socket socket = sc.accept();

        System.out.println("Client Connected");

        DataInputStream in = new DataInputStream(socket.getInputStream());
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());

        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));

        String clientMsg = in.readUTF();

        System.out.println("Client Said" + clientMsg);

        out.writeUTF("Hello bro nice to connect you");
        out.flush();

        String fileName = in.readUTF();

        long fileSize = in.readLong();

        System.out.println("Recieving file bro ");
        FileOutputStream fout = new FileOutputStream("recieved" + fileName);

        byte buff[] = new byte[4096];

        long remaining = fileSize;

        while(remaining > 0){

            int bytesRead = in.read(buff, 0, (int)Math.min(buff.length, remaining));

            if(bytesRead == -1){
                break;
            }

            fout.write(buff, 0, bytesRead);
            remaining -= bytesRead;

        }
        if(remaining!=0){
            throw new EOFException();
        }
        fout.close();
        out.writeUTF("Recieved file" + fileName);
        out.flush();
    }
}
