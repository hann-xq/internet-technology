package client;

import com.fasterxml.jackson.databind.ObjectMapper;
import messages.BroadcastMessage;
import messages.LogInMessage;
import messages.StatusMessage;
import messages.Message;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class Client {
    private final ObjectMapper mapper = new ObjectMapper();
    String SERVER_ADDRESS = "127.0.0.1";
    int SERVER_PORT = 1337;
    Scanner scanner = new Scanner(System.in);
    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;
    private boolean isLoggedIn = false;


    public static void main(String[] args) throws IOException, InterruptedException {
        new Client().run();
    }

    public void run() throws IOException, InterruptedException {
        startConnection();
        // wait until READY message
        // login and keep trying until successful
        startServerResponseThread();
        logIn();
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
        // split header until the space
        // HashMap: key = headers; values = Consumer classes for each message type
        if (serverResponse.equals("PING")) {
            sendMessage("PONG");
        }
        if (serverResponse.startsWith("ENTER_RESP ")) {
            StatusMessage sm = deserializeStatusMessage(serverResponse.substring("ENTER_RESP ".length()));
            if (sm.status().equals("OK")) {
                synchronized (this) {
                    isLoggedIn = true;
                    notify();
                }
            } else {
                System.out.println(parseErrorCode(sm.code()));
                synchronized (this) {
                    notify();
                }
            }
        }
        if (serverResponse.startsWith("BROADCAST ")) {
            BroadcastMessage bm = deserializeBroadcastMessage(serverResponse.substring("BROADCAST ".length()));
            System.out.println(bm.username() + ": " + bm.message());
        }
        if (serverResponse.startsWith("BROADCAST_RESP ")) {
            StatusMessage sm = deserializeStatusMessage(serverResponse.substring("BROADCAST_RESP ".length()));
            if (sm.status().equals("ERROR")) {
                System.out.println(parseErrorCode(sm.code()));
            }
        }
        if (serverResponse.startsWith("JOINED ")) {
            LogInMessage user = deserializeLogInMessage(serverResponse.substring("LEFT ".length()));
            System.out.println("**@" + user.username() + " joined the chat**");
        }
        if (serverResponse.startsWith("LEFT ")) {
            LogInMessage user = deserializeLogInMessage(serverResponse.substring("LEFT ".length()));
            System.out.println("**@" + user.username() + " left the chat**");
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
            Message message = new Message(body);
            sendMessage("BROADCAST_REQ " + serializeMessage(message));
        }
    }

    public void sendMessage(String message) {
        writer.println(message);
        writer.flush();
    }

    public void logIn() throws  InterruptedException {
        while (!isLoggedIn) {
            System.out.println("Enter your username to log in: ");
            String username = scanner.nextLine();
            LogInMessage logInMessage = new LogInMessage(username);
            try {
                sendMessage("ENTER " + this.serializeMessage(logInMessage));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            synchronized (this) {
                wait(); // Wait until the server response
            }
        }
        System.out.println("Log in successful.");
    }

    public String parseErrorCode(int code) {
        return switch (code) {
            case 5000 -> "ERROR: User with this name already exists";
            case 5001 -> "ERROR: Username has an invalid format or length";
            case 5002 -> "ERROR: Already logged in";
            case 6000 -> "ERROR: User is not logged in";
            default -> null;
        };
    }

    public void printMenu() throws IOException {
        System.out.println("\n----- Chat Application -----\n");
        System.out.println("--- USER GUIDE ---");
        System.out.println("Send message to all: @all <your message>");
        System.out.println("See user guide: /help");
        System.out.println("Log out: /bye\n");
    }

    private String serializeMessage(Object message) throws IOException {
        return mapper.writeValueAsString(message);
    }

    private BroadcastMessage deserializeBroadcastMessage(String message) throws IOException {
        return mapper.readValue(message, BroadcastMessage.class);
    }

    private StatusMessage deserializeStatusMessage(String message) throws IOException {
        return mapper.readValue(message, StatusMessage.class);
    }

    private LogInMessage deserializeLogInMessage(String message) throws IOException {
        return mapper.readValue(message, LogInMessage.class);
    }
}
