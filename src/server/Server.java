package server;

import messages.Ready;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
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
                ServerClient client = new ServerClient(socket, this);

                connectedUsers.add(client);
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

    public Set<ServerClient> getConnectedUsers() {
        return Collections.unmodifiableSet(connectedUsers);
    }

    public boolean usernameExists(String username) {
        for (ServerClient client : connectedUsers) {
            if (client.username.equals(username)) {
                return true;
            }
        }
        return false;
    }

    public void sendReadyMessage() {
        Ready readyMessage = new Ready("1.6.0");
        //TODO: send READY message
    }

}
