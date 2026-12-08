package org.example;

import java.io.*;
import java.net.Socket;

public class TCP_Client_AriTrig {
    public static void main(String[] args)throws IOException {
        Socket socket = new Socket("localhost", 3333);

        DataInputStream in = new DataInputStream(socket.getInputStream());
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());
        System.out.println("Client Ready");
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));

        while(true){
            System.out.println("Enter choice 1 : Arithmetic 2 : Trignometirc");

            int choice = Integer.parseInt(br.readLine());
            out.writeInt(choice);
            out.flush();
            if(choice == 1){

                System.out.println("Enter number 1");
                double num1 = Double.parseDouble(br.readLine());
                System.out.println("Enter number 2");
                double num2 = Double.parseDouble(br.readLine());

                System.out.println("Enter operation : +,-,*,/");
                String oper = br.readLine();

                out.writeDouble(num1);
                out.writeDouble(num2);
                out.writeUTF(oper);

                out.flush();
                System.out.println("Sent the operation to server");
                String response = in.readUTF();
                System.out.println("SErver sent the answer : " + response);
            }else if (choice == 2) {

                System.out.println("Enter angle in degrees");
                double angle = Double.parseDouble(br.readLine());

                System.out.println("Enter trignometric operation to perform");
                String oper = br.readLine();

                out.writeDouble(angle);
                out.writeUTF(oper);
                out.flush();

                System.out.println("SEnt the angle and oper");
                String response = in.readUTF();
                System.out.println("Server said "+ response + " is the answer");

            }else{
                System.out.println("Enter a good number next time bro");
                break;
            }
        }
    }
}