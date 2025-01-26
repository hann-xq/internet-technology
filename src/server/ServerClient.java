package server;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.PongError;
import server.handlers.*;
import server.handlers.fileTransfer.FileReceiveRespHandler;
import server.handlers.fileTransfer.FileSendReqHandler;
import server.handlers.rpsGame.GamePlayReqHandler;
import server.handlers.rpsGame.StartGameReqHandler;

import java.io.*;
import java.net.Socket;
import java.util.HashMap;
import java.util.Timer;
import java.util.TimerTask;

public class ServerClient {
    public boolean pongReceived = true;
    protected String username;
    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;
    private Server server;
    private ObjectMapper mapper = new ObjectMapper();
    private HashMap<String, MessageHandler> messageConsumers = new HashMap<>();
    private Timer pingTimer;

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
        pingTimer = new Timer();
        pingTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                pongReceived = false;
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

                System.out.println(this.getUsername() + " --> " + clientRequest);
                processClientRequest(clientRequest);
            }

            if (this.getUsername() != null) {
                this.server.removeLoggedInUser(this.getUsername()); // remove this client from the list of logged-in user
            }

            if (this.pingTimer != null) {
                stopPingThread();
            }
            System.out.println(this.getUsername() + " logged out");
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
        messageConsumers.put("BYE", new ByeHandler(this.server, this));
        messageConsumers.put("ENTER", new EnterHandler(this.server, this));
        messageConsumers.put("BROADCAST_REQ", new BroadcastReqHandler(this.server, this));
        messageConsumers.put("PONG", new PongHandler(this));
        messageConsumers.put("LIST_REQ", new ListReqHandler(this.server, this));
        messageConsumers.put("DIRECT_REQ", new DirectReqHandler(this.server, this));
        messageConsumers.put("START_GAME_REQ", new StartGameReqHandler(this.server, this));
        messageConsumers.put("GAME_PLAY_REQ", new GamePlayReqHandler(this.server, this));
        messageConsumers.put("FILE_SEND_REQ", new FileSendReqHandler(this.server,this));
        messageConsumers.put("FILE_RECEIVE_RESP", new FileReceiveRespHandler(this.server, this));
    }

    public void sendMessage(String command, Object message) throws JsonProcessingException {
        this.writer.println(command + " " + this.mapper.writeValueAsString(message));
        this.writer.flush();
        System.out.println(this.getUsername() + " <-- " + command + " " + this.mapper.writeValueAsString(message));
    }

    public void sendMessage(String command) {
        this.writer.println(command);
        this.writer.flush();
        System.out.println(this.getUsername() + " <-- " + command);
    }

    public void stopPingThread() {
        this.pingTimer.cancel();
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
