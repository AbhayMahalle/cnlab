package org.example;

import java.io.IOException;
import java.net.*;
import java.util.Scanner;

public class ClientARQ {
    public static void main(String[] args) throws IOException {
        DatagramSocket socket = new DatagramSocket();
        InetAddress serverAddress = InetAddress.getByName("localhost");
        int serverPort = 3333;

        System.out.println("STOP_AND_WAIT_ARQ");
        Scanner sc = new Scanner(System.in);
        String msg = sc.next();
        socket.setSoTimeout(5000);
        int sequenceNumber = 0;
        for(int i = 0; i < msg.length(); i++){
            char bit = msg.charAt(i);
            boolean acknowledged = false;
            while(!acknowledged){
                String frame = sequenceNumber + ":" + bit;
                byte[] buff = frame.getBytes();
                System.out.println("Sending packet : seq : " + sequenceNumber + " bit " + bit );
                DatagramPacket packet = new DatagramPacket(buff, buff.length, serverAddress,serverPort);
                socket.send(packet);

                try{
                    byte[] ackBuff = new byte[1024];
                    DatagramPacket packet1 = new DatagramPacket(ackBuff, ackBuff.length);
                    System.out.println("Waiting for ack");
                    socket.receive(packet1);

                    String ackFrame = new String(packet1.getData(), 0, packet1.getLength());
                    if(ackFrame.equals("ACK"+sequenceNumber)){
                        System.out.println("ACK Recieved" + ackFrame);
                        acknowledged = true;
                        socket.setSoTimeout(200);
                        try{
                            while(true){
                                byte[] oldbuff = new byte[1024];
                                DatagramPacket packet2 = new DatagramPacket(oldbuff, oldbuff.length);
                                socket.receive(packet2);
                                String oldAckFrame = new String(packet2.getData(), 0, packet2.getLength());
                                System.out.println("Ignored old ack : " + oldAckFrame);
                            }
                        }catch(SocketTimeoutException se){

                        }
                        socket.setSoTimeout(5000);
                        sequenceNumber = 1-sequenceNumber;
                    }else{
                        System.out.println("The Ack is not correct . Waiting for correct ACK");
                    }
                }catch (SocketTimeoutException se){
                    System.out.println("Time out bro");
                    System.out.println("The sequence Number remains" + sequenceNumber);
                    System.out.println("Retransmitting");
                }
            }
        }
        byte[] end = "END".getBytes();
        DatagramPacket packetEnd = new DatagramPacket(end, end.length, serverAddress, serverPort);
        socket.send(packetEnd);
        System.out.println("Transmission Completed");
    }
}