package server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Server {
    private final static int SERVER_PORT = 1337;
    private ServerSocket serverSocket;
    private Set<ServerClient> connectedUsers;

    public static void main(String[] args) {
        new Server().run();
    }

    public Server() {
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        this.connectedUsers = map.newKeySet();
    }

    public void run() {
        startConnection();

        while (true) {
            try {
                Socket socket = serverSocket.accept();
                ServerClient client = new ServerClient(socket);
                connectedUsers.add(client);
                // TODO: Start a message processing thread for each connecting client.
                // TODO: Start a ping thread for each connecting client.
            } catch (IOException e) {
                System.err.println("Accept failed");
            }
        }
    }

    public void startConnection() {
        try {
            this.serverSocket = new ServerSocket(SERVER_PORT);
        } catch (IOException e) {
            System.err.println("Could not listen on port: " + SERVER_PORT);
        }
    }

}
