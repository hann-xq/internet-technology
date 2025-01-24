package client;

import client.handlers.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.*;

import java.io.*;
import java.net.Socket;
import java.util.HashMap;
import java.util.Scanner;
import java.util.function.Consumer;

public class Client {
    private final static String SERVER_ADDRESS = "127.0.0.1";
    private final static int SERVER_PORT = 1337;
    private final ObjectMapper mapper = new ObjectMapper();
    Scanner scanner = new Scanner(System.in);
    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;
    private HashMap<String, Consumer<String>> messageConsumers = new HashMap<>();
    private String username;

    public Client() {
        createMessageConsumer();
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        new Client().run();
    }

    public void run() throws IOException, InterruptedException {
        startConnection();
        System.out.println(reader.readLine()); // wait for READY message
        logIn();
        startServerResponseThread();
        printMenu();

        // Read messages from the console and send to the server
        String userInput;
        while (true) {
            userInput = scanner.nextLine();
            processClientRequest(userInput);
        }
    }

    public void startConnection() throws IOException {
        this.socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
        InputStream is = socket.getInputStream();
        OutputStream os = socket.getOutputStream();
        this.reader = new BufferedReader(new InputStreamReader(is));
        this.writer = new PrintWriter(os);

    }

    public void startServerResponseThread() {
        new Thread(() -> {
            try {
                String serverResponse;
                while ((serverResponse = reader.readLine()) != null) {
                    processServerResponse(serverResponse);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }, "Server Response").start();
    }

    public void processServerResponse(String serverResponse) throws IOException {
        String[] splitStrings = serverResponse.split(" ", 2);
        String header = splitStrings[0];
        String body = serverResponse.length() > header.length() ? splitStrings[1] : "";

        if (messageConsumers.containsKey(header)) {
            Consumer<String> consumer = messageConsumers.get(header);
            consumer.accept(body);
        }
    }

    public void processClientRequest(String userInput) throws IOException {
        if (userInput.startsWith("/bye")) {
            sendMessage("BYE");
            System.exit(0);
        }
        if (userInput.startsWith("/help")) {
            printMenu();
        }
        if (userInput.startsWith("@all")) {
            String body = userInput.substring("@all ".length());
            sendMessage("BROADCAST_REQ", new BroadcastReq(body));
        }
        if (userInput.startsWith("/list")) {
            sendMessage("LIST_REQ");
        }
        if (userInput.startsWith("direct@")) {
            String body = userInput.substring("direct@ ".length());
            String[] splitStrings = body.split(" ", 2);
            String username = splitStrings[0];
            String message = splitStrings[1];
            sendMessage("DIRECT_REQ", new DirectReq(username, message));
        }
        if (userInput.startsWith("/game")) {
            String[] splitStrings = userInput.split(" ", 2);
            String body = splitStrings[1];
            sendMessage("START_GAME_REQ", new StartGameReq(body));
        }
        if (userInput.startsWith("/rps")) {
            String[] splitStrings = userInput.split(" ", 2);
            String body = splitStrings[1];
            sendMessage("GAME_PLAY_REQ", new GamePlayReq(body));
        }
    }

    public void sendMessage(String command, Object message) throws JsonProcessingException {
        this.writer.println(command + " " + this.mapper.writeValueAsString(message));
        this.writer.flush();
    }

    public void sendMessage(String command) {
        this.writer.println(command);
        this.writer.flush();
    }

    public void logIn() {
        boolean isLoggedIn = false;
        while (!isLoggedIn) {
            System.out.println("Enter your username to log in: ");
            String username = scanner.nextLine();
            try {
                sendMessage("ENTER", new Enter(username));

                String response = reader.readLine();
                String responseStatus = response.split(" ", 2)[1];
                EnterResp sm = mapper.readValue(responseStatus, EnterResp.class);

                if (sm.status().equals("OK")) {
                    isLoggedIn = true;
                    this.username = username;
                } else {
                    System.out.println(parseErrorCode(sm.code()));
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        System.out.println("Log in successful.");
    }

    private void createMessageConsumer() {
        messageConsumers.put("PING", response -> {
            sendMessage("PONG");
        });
        messageConsumers.put("BROADCAST", new BroadcastHandler());
        messageConsumers.put("BROADCAST_RESP", new BroadcastRespHandler());
        messageConsumers.put("JOINED", new JoinedHandler());
        messageConsumers.put("LEFT", new LeftHandler());
        messageConsumers.put("UNKNOWN_COMMAND", new UnknownCommandHandler());
        messageConsumers.put("PARSE_ERROR", new ParseErrorHandler());
        messageConsumers.put("LIST", new ListHandler());
        messageConsumers.put("DIRECT_RESP", new DirectRespHandler());
        messageConsumers.put("DIRECT", new DirectHandler());
        messageConsumers.put("START_GAME_RESP", new StartGameRespHandler());
        messageConsumers.put("GAME_STARTED", new GameStartedHandler());
        messageConsumers.put("GAME_PLAY_RESP", new GamePlayRespHandler());
        messageConsumers.put("RESULT", new ResultHandler(this));
    }

    public String parseErrorCode(int code) {
        return switch (code) {
            case 5000 -> "ERROR: User with this name already exists";
            case 5001 -> "ERROR: Username has an invalid format or length";
            case 5002 -> "ERROR: Already logged in";
            case 6000 -> "ERROR: User is not logged in";
            case 7000 -> "ERROR: No pong received";
            case 8000 -> "ERROR: Pong without ping";
            case 4000 -> "ERROR: No user with such username";
            default -> null;
        };
    }

    public void printMenu() {
        System.out.println("\n----- Chat Application -----\n");
        System.out.println("--- USER GUIDE ---");
        System.out.println("- Send message to all: @all <your message>");
        System.out.println("- See all users: /list");
        System.out.println("- Send direct message: direct@ <recipient_username> <your message>");
        System.out.println("- Play Rock/Paper/Scissors with another user: /game <username>\n" +
                "\tTo make a move: \n\t\t/rps r (for rock) \n\t\t/rps p (for paper) \n\t\t/rps s (for scissors)");
        System.out.println("- See user guide: /help");
        System.out.println("- Log out: /bye\n");
    }

    public String getUsername() {
        return username;
    }
}
