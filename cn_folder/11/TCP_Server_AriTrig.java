package org.example;


import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class TCP_Server_AriTrig {
    public static void main(String[] args) throws IOException {
        ServerSocket sc = new ServerSocket(3333);
        Socket socket = sc.accept();

        System.out.println("Client connected");

        DataInputStream in= new DataInputStream(socket.getInputStream());
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());

        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));

        while(true){
            int clChoice = in.readInt();

            if(clChoice==1){
                double num1 = in.readDouble();
                double num2 = in.readDouble();

                String oper = in.readUTF();

                System.out.println("Client data : num1 : " + num1 + " oper : "+ oper+ " num2 : "+ num2);

                if(oper.equals("+")){
                    System.out.println("Sending answer");
                    out.writeUTF(String.valueOf(num1 + num2));

                    out.flush();
                }else if(oper.equals("-")){
                    System.out.println("Sending answer");
                    out.writeUTF(String.valueOf(num1 - num2));
                    out.flush();
                }else if(oper.equals("*")){
                    System.out.println("Sending answer");
                    out.writeUTF(String.valueOf(num1 * num2));
                    out.flush();
                }else if(oper.equals("/")){
                    System.out.println("Sending answer");
                    out.writeUTF(String.valueOf(num1 / num2));
                    out.flush();
                }else{
                    out.writeUTF("Enter valid operation");
                    continue;
                }
                out.flush();
            }else if(clChoice == 2){
                Double angle = in.readDouble();
                String oper = in.readUTF();

                double radians = Math.toRadians(angle);
                System.out.println("The lciente sent "+ angle + oper);
                if(oper.equals("sin")){
                    System.out.println("Sending answer");
                    out.writeUTF(String.valueOf(Math.sin(radians)));
                    out.flush();
                }else if(oper.equals("cos")){
                    System.out.println("Sending answer");

                    out.writeUTF(String.valueOf(Math.cos(radians)));
                    out.flush();
                }else if(oper.equals("tan")){
                    if(Math.cos(radians) < 1e-10){

                        out.writeUTF("Enter valid degree");
                        out.flush();
                        continue;
                    }
                    System.out.println("Sending answer");
                    out.writeUTF(String.valueOf(Math.tan(radians)));
                    out.flush();
                }else{
                    out.writeUTF("Enter valid operation");
                    out.flush();
                    continue;
                }
            }else{
                out.flush();
                break;
            }
        }

    }
}
