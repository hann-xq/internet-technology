import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.net.*;
import java.util.Scanner;

public class Client {
    String SERVER_ADDRESS = "127.0.0.1";
    int SERVER_PORT = 1337;
    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;
    Scanner scanner = new Scanner(System.in);
    private final ObjectMapper mapper = new ObjectMapper();


    public static void main(String[] args) throws IOException {
        new Client().run();
    }

    public void run() throws IOException {
        startConnection();
        logIn();
        startServerResponseThread();
        printMenu();

        // Read messages from the console and send to the server

        String userInput;
        while (true) {
            userInput = scanner.nextLine();
            sendRequest(userInput);
            // The flush method sends the messages from the output buffer to client.
            writer.flush();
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

    private void startServerResponseThread() {
        // Start a thread to handle server messages
        new Thread(() -> {
            try {
                String serverResponse;
                while ((serverResponse = reader.readLine()) != null) {
                    System.out.println("Server response: " + serverResponse);
                    processServerResponse(serverResponse);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void processServerResponse(String serverResponse) throws IOException {
        if (serverResponse.startsWith("ENTER_RESP {\"status\":\"ERROR\"")) {

        }
        if (serverResponse.startsWith("BROADCAST ")) {
            BroadcastMessage bm = deserializeBroadcastMessage(serverResponse.substring("BROADCAST ".length()));
            System.out.println(bm.username() + ": " + bm.message());
        }
    }

    public void sendRequest(String userInput) throws IOException {
        if (userInput.startsWith("/bye")) {
            writer.println("BYE");
            System.exit(0);
        }
        if (userInput.startsWith("/help")) {
            printMenu();
        }
        if (userInput.startsWith("@all")) {
            String body = userInput.substring("@all ".length());
            Message message = new Message(body);
            writer.println("BROADCAST_REQ " + serializeMessage(message));
        }
    }

    public void logIn() throws IOException {
        System.out.println("\n----- Chat Application -----\n");
        System.out.println("Enter your username to log in: ");
        String username = scanner.nextLine();
        writer.println("ENTER {\"username\":\"" + username + "\"}");
        writer.flush();

        String response = reader.readLine();
        System.out.println("Server response: " + response);
    }

    public void printMenu() throws IOException {
        System.out.println("\n----- Chat Application -----\n");
        System.out.println("USER GUIDE:\n");
        System.out.println("Send message to all: @all <your message>");
        System.out.println("See user guide: /help");
        System.out.println("Log out: /bye\n");
    }

    public String serializeMessage(Message message) throws IOException {
        return mapper.writeValueAsString(message);
    }

    private Message deserializeMessage(String message) throws IOException {
        return mapper.readValue(message, Message.class);
    }

    private BroadcastMessage deserializeBroadcastMessage(String message) throws IOException {
        return mapper.readValue(message, BroadcastMessage.class);
    }

}
