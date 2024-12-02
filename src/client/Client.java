package client;

import client.handlers.BroadcastHandler;
import client.handlers.JoinedHandler;
import client.handlers.LeftHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.Enter;
import messages.BroadcastReq;
import messages.Status;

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

    public Client() {
        createMessageConsumer();
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        new Client().run();
    }

    public void run() throws IOException, InterruptedException {
        startConnection();
        reader.readLine(); // wait for READY message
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
        // Get the input and output stream from the socket.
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
            BroadcastReq message = new BroadcastReq(body);
            sendMessage("BROADCAST_REQ " + serializeMessage(message));
        }
    }

    public void sendMessage(String message) {
        writer.println(message);
        writer.flush();
    }

    public void logIn() {
        boolean isLoggedIn = false;
        while (!isLoggedIn) {
            System.out.println("Enter your username to log in: ");
            String username = scanner.nextLine();
            Enter enterMessage = new Enter(username);
            try {
                sendMessage("ENTER " + this.serializeMessage(enterMessage));

                String response = reader.readLine().split(" ", 2)[1];
                Status sm = deserializeStatusMessage(response);

                if (sm.status().equals("OK")) {
                    isLoggedIn = true;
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
        messageConsumers.put("BROADCAST_RESP", response -> {
            try {
                Status sm = deserializeStatusMessage(response);
                if (sm.status().equals("ERROR")) {
                    System.out.println(parseErrorCode(sm.code()));
                }
            } catch (IOException e) {
                System.err.println("Deserializing broadcast response message failed.");
            }
        });
        messageConsumers.put("JOINED", new JoinedHandler());
        messageConsumers.put("LEFT", new LeftHandler());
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
        System.out.println("Send message to all: @all <your message>");
        System.out.println("See user guide: /help");
        System.out.println("Log out: /bye\n");
    }

    private String serializeMessage(Object message) throws IOException {
        return mapper.writeValueAsString(message);
    }

    private Status deserializeStatusMessage(String message) throws IOException {
        return mapper.readValue(message, Status.class);
    }

}
