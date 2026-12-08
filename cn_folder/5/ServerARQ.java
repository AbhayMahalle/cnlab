package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.DatagramPacket;
import java.net.DatagramSocket;

public class ServerARQ {
    public static void main(String[] args)throws Exception{
        DatagramSocket socket = new DatagramSocket(3333);
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        System.out.println("Mein server hoon");
        System.out.println("wAiting for data bro");
        int expectedSequenceNumber = 0;
        int pendingAckSeqNo = -1;
        String message = "";
        while(true){
            byte[] buff = new byte[1024];
            DatagramPacket packet = new DatagramPacket(buff, buff.length);
            socket.receive(packet);
            String frame = new String(packet.getData(), 0, packet.getLength());
            if(frame.equals("END")){
                System.out.println("Transmission completed");
                System.out.println("Message = "+ message);
                break;
            }
            String[] parts = frame.split(":");
            int seq = Integer.parseInt(parts[0]);
            String bit = parts[1];
            System.out.println("Received Bit : " + seq + ":" + bit);
            boolean newbit = (seq == expectedSequenceNumber);
            if(newbit){
                expectedSequenceNumber = 1 - expectedSequenceNumber;
                message += bit;
                pendingAckSeqNo = seq;
                System.out.println("Received bit ");
            }else{
                System.out.println("Duplicate bit received");
                System.out.println("Message unchanged"+ message);
                if(pendingAckSeqNo != seq){
                    sendAck(socket, packet, seq);
                    System.out.println("Automatic sending ack for already acknowledged");
                    continue;
                }
            }
            System.out.println("Send ACK ? (yes / NO)");
            String userAck = br.readLine().toLowerCase();
            if(userAck.equals("yes")){
                sendAck(socket, packet, seq);
                pendingAckSeqNo = -1;
                System.out.println("Sent ack tro client");
            }else{
                System.out.println("No ack was sent");
                System.out.println("Client will timeout and retranmit");
            }
        }
    }
    static void sendAck(DatagramSocket socket , DatagramPacket packet , int seq) throws IOException {
        String frame = "ACK" + seq;
        byte[] buff = frame.getBytes();
        DatagramPacket ackPacket = new DatagramPacket(buff, buff.length, packet.getAddress(), packet.getPort());
        socket.send(ackPacket);
    }
}