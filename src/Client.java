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

    public static void main(String[] args) throws IOException {
        new Client().run();
    }

    public void run() throws IOException {
        startConnection();
        System.out.println(reader.readLine());

        logIn();

        // Start a thread to handle server messages
        new Thread(() -> {
            try {
                String serverResponse;
                while ((serverResponse = reader.readLine()) != null) {
                    System.out.println("Server response: " + serverResponse);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();

        // Read messages from the console and send to the server
        String userInput;
        while (true) {
            userInput = scanner.nextLine();

            writer.println(sendMessage(userInput));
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

    public String sendMessage(String userInput) {
        if (userInput.equalsIgnoreCase("BYE")) {
            return "BYE";
        } else {
            return new String("BROADCAST_REQ {\"message\":\"" + userInput + "\"}");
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

}
