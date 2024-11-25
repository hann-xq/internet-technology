package server;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.ConcurrentHashMap;

public class Server {
    private final static int SERVER_PORT = 1337;
    private ServerSocket serverSocket;
    private ConcurrentHashMap<String, Integer> connectedUsers;

    public static void main(String[] args) {
        new Server().run();
    }

    public Server() {
        this.connectedUsers = new ConcurrentHashMap<>();
    }

    public void run() {
        startConnection();

        while (true) {
            try {
                Socket socket = serverSocket.accept();
                InputStream inputStream = socket.getInputStream();
                OutputStream outputStream = socket.getOutputStream();
                PrintWriter writer = new PrintWriter(outputStream);
                // TODO: Start a message processing thread for each connecting client.
                // TODO: Start a ping thread for each connecting client.
            } catch (IOException e) {
                System.err.println("Accept failed");
            }
        }
    }

    public void startConnection() {
        try {
            this.serverSocket = new ServerSocket(SERVER_PORT);
        } catch (IOException e) {
            System.err.println("Could not listen on port: " + SERVER_PORT);
        }
    }

    public void startPingThread() {
        new Thread(() -> {
            Timer timer = new Timer();
            timer.schedule(new TimerTask() {
                @Override
                public void run() {
                    try {

                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }, 0, 3000);
        }, "Ping thread").start();
    }
}
