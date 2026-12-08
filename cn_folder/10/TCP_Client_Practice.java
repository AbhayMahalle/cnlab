package org.example;

import java.io.*;
import java.net.Socket;

public class TCP_Client_Practice {

    public static void main(String[] args)throws Exception{
        Socket socket = new Socket("localhost", 3333);

        System.out.println("Client connected");
        DataInputStream in = new DataInputStream(socket.getInputStream());

        DataOutputStream out = new DataOutputStream(socket.getOutputStream());

        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));

        String msg = br.readLine();

        out.writeUTF("Client said " + msg);

        out.flush();

        String response = in.readUTF();

        System.out.println("Server said" + response);

        System.out.println("Enter a File Path to send ");

        String filePath = br.readLine();

        File file = new File(filePath);

        if(!file.exists()){
            System.out.println("File dont exist");

            out.writeUTF("");
            out.flush();
        }

        if(!file.isFile()){
            System.out.println("Entered filepath is not a file");

            out.writeUTF("");
            out.flush();
        }

        String fileName = file.getName();
        out.writeUTF(fileName);

        out.flush();

        long fileLen = file.length();
        out.writeLong(fileLen);
        out.flush();

        FileInputStream fin = new FileInputStream(file);

        byte buff[] = new byte[4096];

        int bytesRead;

        while((bytesRead = fin.read(buff)) != -1){

            out.write(buff , 0, bytesRead);
        }
        out.flush();
        fin.close();
        String responseF = in.readUTF();

        System.out.println("THe server said:" + responseF);
    }
}
