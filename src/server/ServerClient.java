package server;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.PongError;
import server.handlers.BroadcastReqHandler;
import server.handlers.EnterHandler;
import server.handlers.MessageHandler;
import server.handlers.PongHandler;

import java.io.*;
import java.net.Socket;
import java.util.HashMap;
import java.util.Timer;
import java.util.TimerTask;

public class ServerClient {
    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;
    private Server server;
    protected String username;
    private ObjectMapper mapper = new ObjectMapper();
    private HashMap<String, MessageHandler> messageConsumers = new HashMap<>();
    public boolean pongReceived = true;

    public ServerClient(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
        setUpStreams();
        createMessageConsumer();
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
        Timer timer = new Timer();
        timer.schedule(new TimerTask() {
            @Override
            public void run() {
                sendMessage("PING");
                new Timer().schedule(new TimerTask() {
                    @Override
                    public void run() {
                        if (!pongReceived) {
                            try {
                                sendMessage("HANGUP", new PongError(7000));
                            } catch (JsonProcessingException e) {
                                System.err.println("Error sending hang up pong error" + e.getMessage());
                            }
                        }
                    }
                }, 3000);
            }
        }, 10000, 10000);
    }

    public void processMessagesThread() {
        new Thread(() -> {
            while (true) {
                String clientRequest;

                try {
                    clientRequest = reader.readLine();
                } catch (IOException e) {
                    System.err.println("Error reading from client");
                    break;
                }

                if (clientRequest == null) {
                    break;
                }

                System.out.println("--> " + clientRequest);
                processClientRequest(clientRequest);
            }

            this.server.removeLoggedInUser(this); // remove this client from the list of logged-in user
        }, "Message thread").start();
    }

    private void processClientRequest(String clientRequest) {
        String[] splitStrings = clientRequest.split(" ", 2);
        String header = splitStrings[0];
        String body = clientRequest.length() > header.length() ? splitStrings[1] : "";

        if (messageConsumers.containsKey(header)) {
            MessageHandler consumer = messageConsumers.get(header);
            consumer.handle(body);
        } else {
            sendMessage("UNKNOWN_COMMAND");
        }
    }

    private void createMessageConsumer() {
        messageConsumers.put("ENTER", new EnterHandler(this.server, this));
        messageConsumers.put("BROADCAST_REQ", new BroadcastReqHandler(this.server, this));
        messageConsumers.put("PONG", new PongHandler(this));
    }

    public void sendMessage(String command, Object message) throws JsonProcessingException {
        this.writer.println(command + " " + this.mapper.writeValueAsString(message));
        this.writer.flush();
        System.out.println("<-- " + command + " " + this.mapper.writeValueAsString(message));
    }

    public void sendMessage(String command) {
        this.writer.println(command);
        this.writer.flush();
        System.out.println("<-- " + command);
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
