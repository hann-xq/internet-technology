package server;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.Ready;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Server {
    private final static int SERVER_PORT = 1337;
    private final static String SERVER_VERSION = "1.6.0";
    private ServerSocket serverSocket;
    private Set<ServerClient> loggedInUsers;
    private ObjectMapper mapper = new ObjectMapper();


    public static void main(String[] args) {
        new Server().run();
    }

    public Server() {
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        this.loggedInUsers = map.newKeySet();
    }

    public void run() {
        startConnection();

        while (true) {
            try {
                Socket socket = serverSocket.accept();
                ServerClient client = new ServerClient(socket, this);
                sendReadyMessage(client);
            } catch (IOException e) {
                System.err.println("Accept failed");
            }
        }
    }

    public void startConnection() {
        try {
            this.serverSocket = new ServerSocket(SERVER_PORT);
            System.out.println("Starting server version 1.6.0 on port 1337");
        } catch (IOException e) {
            System.err.println("Could not listen on port: " + SERVER_PORT);
        }
    }

    public Set<ServerClient> getLoggedInUsers() {
        return Collections.unmodifiableSet(loggedInUsers);
    }

    public boolean usernameExists(String username) {
        for (ServerClient client : loggedInUsers) {
            if (client.username.equals(username)) {
                return true;
            }
        }
        return false;
    }

    public void sendReadyMessage(ServerClient client) {
        Ready readyMessage = new Ready(SERVER_VERSION);
        try {
            client.sendMessage("READY", readyMessage);
        } catch (JsonProcessingException e) {
            System.err.println("Could not serialize ready message");
        }
    }

    public void addLoggedInUser(ServerClient client) {
        loggedInUsers.add(client);
    }

    public void removeLoggedInUser(ServerClient client) {
        loggedInUsers.remove(client);
    }

    public boolean alreadyLoggedIn(ServerClient client) {
        return loggedInUsers.contains(client);
    }
}
