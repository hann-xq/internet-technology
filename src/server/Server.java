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
    private ConcurrentHashMap<String, ServerClient> loggedInUsers;


    public static void main(String[] args) {
        new Server().run();
    }

    public Server() {
        ConcurrentHashMap<String, ServerClient> map = new ConcurrentHashMap<>();
        this.loggedInUsers = map;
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

    public Set<String> getLoggedInUsers() {
        return Collections.unmodifiableSet(loggedInUsers.keySet());
    }

    public boolean usernameExists(String username) {
        return loggedInUsers.containsKey(username);
    }

    public void sendReadyMessage(ServerClient client) {
        Ready readyMessage = new Ready(SERVER_VERSION);
        try {
            client.sendMessage("READY", readyMessage);
        } catch (JsonProcessingException e) {
            System.err.println("Could not serialize ready message");
        }
    }

    public void addLoggedInUser(String username, ServerClient client) {
        loggedInUsers.put(username, client);
    }

    public void removeLoggedInUser(String username) {
        loggedInUsers.remove(username);
    }

    public boolean alreadyLoggedIn(ServerClient client) {
        return loggedInUsers.containsValue(client);
    }

    public ServerClient getLoggedInUser(String username) {
        return loggedInUsers.get(username);
    }
}
