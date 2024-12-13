package server;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import server.handlers.BroadcastReqHandler;
import server.handlers.EnterHandler;
import server.handlers.MessageHandler;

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
    private boolean pongReceived = false;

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
                // TODO start another timer (3 secs) that checks the boolean
            }
        }, 0, 10000);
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
            //TODO: implement invalid msg header
            sendMessage("UNKNOWN_COMMAND");
        }
    }

    private void createMessageConsumer() {
        messageConsumers.put("ENTER", new EnterHandler(this.server, this));
        messageConsumers.put("BROADCAST_REQ", new BroadcastReqHandler(this.server, this));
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
