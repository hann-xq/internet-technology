package server;

import server.handlers.EnterHandler;

import java.io.*;
import java.net.Socket;
import java.util.HashMap;
import java.util.Timer;
import java.util.TimerTask;
import java.util.function.Consumer;

public class ServerClient {
    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;
    private HashMap<String, Consumer<String>> messageConsumers = new HashMap<>();

    public ServerClient(Socket socket) {
        this.socket = socket;
        setUpStreams();
        startPingThread();
        processMessagesThread();
    }

    public void setUpStreams() {
        try {
            InputStream is = socket.getInputStream();
            OutputStream os = socket.getOutputStream();
            this.reader = new BufferedReader(new InputStreamReader(is));
            this.writer = new PrintWriter(os);

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void startPingThread() {
        new Thread(() -> {
            Timer timer = new Timer();
            timer.schedule(new TimerTask() {
                @Override
                public void run() {
                    try {
                        writer.println("PING");
                        writer.flush();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }, 0, 3000);
        }, "Ping thread").start();
    }

    public void processMessagesThread() {
        new Thread(() -> {
            String clientRequest;
            while (true) {
                try {
                    if ((clientRequest = reader.readLine()) == null) {
                        processClientRequest(clientRequest);
                    };
                } catch (IOException e) {
                    System.err.println("Error reading from client");
                }

            }
        });
    }

    private void processClientRequest(String clientRequest) {
        String[] splitStrings = clientRequest.split(" ", 2);
        String header = splitStrings[0];
        String body = clientRequest.length() > header.length() ? splitStrings[1] : "";


    }

    private void createMessageConsumer() {
        messageConsumers.put("ENTER", new EnterHandler());
    }
}
