package org.example;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class TCP_Audio_Vedio_Server {

    public static void main(String[] args) throws IOException {

        ServerSocket sc = new ServerSocket(3333);
        Socket socket= sc.accept();

        DataInputStream in = new DataInputStream(socket.getInputStream());
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());

        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));

        while(true){
            int choice = in.readInt();
            System.out.println("Choice: " + choice);

            if(choice == 1 || choice == 2){
                String fileName = in.readUTF();
                if(fileName.isEmpty()){
                    continue;
                }
                long fileSize = in.readLong();
                FileOutputStream fout = new FileOutputStream("recieved" + fileName);

                byte buff[] = new byte[4096];

                long remaining = fileSize;

                while(remaining > 0){
                    int bytesRead = in.read(buff, 0, (int)Math.min(buff.length, remaining));

                    if(bytesRead==-1){
                        System.out.println("File has abrupted abnormally");
                        break;
                    }

                    fout.write(buff, 0 , bytesRead);
                    remaining -= bytesRead;
                }
                fout.close();
                System.out.println("File recieved succesfully");
                out.writeUTF("Recieved file : "+ fileName);
                out.flush();
            }else{
                break;
            }
        }
    }
}
