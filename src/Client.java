import java.io.*;
import java.net.*;
import java.util.Scanner;

public class Client {
    String SERVER_ADDRESS = "127.0.0.1";
    int SERVER_PORT = 1337;
    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;

    public static void main(String[] args) throws IOException {
        new Client().run();
    }

    public void run() throws IOException {
        startConnection();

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

        System.out.println("----- Chat Application -----\n");
        System.out.println("Enter your username: ");
        Scanner scanner = new Scanner(System.in);
        String username = scanner.nextLine();
        writer.println("ENTER {\"username\":\"" + username + "\"}");

        // Read messages from the console and send to the server
        String userInput;
        while (true) {
            userInput = scanner.nextLine();
            writer.println(userInput);
            // The flush method sends the messages from the output buffer to client.
            writer.flush();
        }


    }

    public void startConnection() throws IOException {
        socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
        // Get the input and output stream from the socket.
        InputStream is = socket.getInputStream();
        OutputStream os = socket.getOutputStream();
        reader = new BufferedReader(new InputStreamReader(is));
        writer = new PrintWriter(os);
    }

    public void processServerMessage(String message) {

    }

}
