package org.example;

import javax.sound.midi.SysexMessage;
import javax.xml.crypto.Data;
import java.io.*;
import java.net.Socket;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class TCP_Audio_Vedio_Client {

    static boolean checkAudioFile(String filePath){
        Set<String> set= new HashSet<String>(Arrays.asList(".mp3", ".wav"));
        int index = filePath.lastIndexOf(".");
        String ext = "";
        if(index==-1){
            index=0;
        }
        for(int i = index ; i < filePath.length(); i++){
            ext += filePath.charAt(i);
        }
        if(set.contains(ext)){
            return true;
        }else{
            return false;
        }
    }
    static boolean checkVedioFile(String filePath){
        Set<String> set= new HashSet<String>(Arrays.asList(".mp4", ".mov"));
        int index = filePath.lastIndexOf(".");
        String ext = "";
        if(index==-1){
            index= 0;
        }
        for(int i = index ; i < filePath.length(); i++){
            ext += filePath.charAt(i);
        }
        if(set.contains(ext)){
            return true;
        }else{
            return false;
        }
    }
    public static void main(String[] args) throws IOException {
        Socket socket= new Socket("localhost", 3333);

        DataInputStream in = new DataInputStream(socket.getInputStream());
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());

        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));



        while(true){
            System.out.println("Enter choice 1: for audio and 2 for vedio");
            int choice = Integer.parseInt(br.readLine());
            out.writeInt(choice);
            out.flush();
            if(choice==1){
                String filePath = br.readLine();

                File file = new File(filePath);

                if(!file.isFile()){
                    System.out.println("Entered file is not file");
                    out.writeUTF("");
                    out.flush();
                    continue;
                }
                if(!file.exists()){
                    System.out.println("Entered file is not file");
                    out.writeUTF("");
                    out.flush();
                    continue;
                }

                if(checkAudioFile(filePath)){
                    FileInputStream fin = new FileInputStream(file);

                    out.writeUTF(file.getName());
                    out.flush();
                    out.writeLong(file.length());
                    out.flush();

                    byte buff[] = new byte[4096];

                    int bytesRead;
                    System.out.println("Sending file........");
                    while((bytesRead = fin.read(buff)) != -1){
                        out.write(buff, 0, bytesRead);
                    }
                    out.flush();
                    fin.close();

                    String response = in.readUTF();
                    System.out.println("Server responded: "+ response);
                }else{
                    System.out.println("Entered file is not audio file");
                    out.writeUTF("");
                    out.flush();
                    continue;
                }
            }else if(choice==2){
                String filePath = br.readLine();

                File file = new File(filePath);
                if(!file.isFile()){
                    System.out.println("Entered file is not file");
                    out.writeUTF("");
                    out.flush();
                    continue;
                }
                if(!file.exists()){
                    System.out.println("Entered file is not file");
                    out.writeUTF("");
                    out.flush();
                    continue;
                }

                if(checkVedioFile(filePath)){
                    FileInputStream fin = new FileInputStream(file);

                    out.writeUTF(filePath);
                    out.flush();
                    out.writeLong(file.length());
                    out.flush();

                    byte buff[] = new byte[4096];
                    int bytesRead;
                    while((bytesRead = fin.read(buff)) != -1){
                        out.write(buff, 0 , bytesRead);
                    }
                    out.flush();
                    String response = in.readUTF();
                    System.out.println("SErver responded with" + response);
                }else{
                    System.out.println("Entered file is not audio file");
                    out.writeUTF("");
                    out.flush();
                    continue;
                }
            }else{
                break;
            }
        }
    }
}
