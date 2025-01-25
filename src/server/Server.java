package server;

import com.fasterxml.jackson.core.JsonProcessingException;
import messages.GameError;
import messages.Ready;
import messages.Result;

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
    private RPSGame rpsGame = null;

    public Server() {
        ConcurrentHashMap<String, ServerClient> map = new ConcurrentHashMap<>();
        this.loggedInUsers = map;
    }

    public static void main(String[] args) {
        new Server().run();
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
        if (username == null) {
            return false;
        }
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
        if (this.rpsGame != null && this.rpsGame.isInGame(username)) {
            if (username.equals(this.rpsGame.getPlayer1())) {
                ServerClient player2 = this.getLoggedInUser(this.rpsGame.getPlayer2());
                try {
                    player2.sendMessage("GAME_ERROR", new GameError("ERROR", 2005));
                } catch (JsonProcessingException e) {
                    System.err.println("Error sending game error");
                }
            }
            this.rpsGame = null;
        }


    }

    public boolean alreadyLoggedIn(ServerClient client) {
        return loggedInUsers.containsValue(client);
    }

    public ServerClient getLoggedInUser(String username) {
        return loggedInUsers.get(username);
    }

    public void startGame(RPSGame rpsGame) {
        this.rpsGame = rpsGame;
    }

    public boolean gameInProgress() {
        return rpsGame != null;
    }

    public String[] getPlayers() {
        String[] players = new String[2];
        players[0] = this.rpsGame.getPlayer1();
        players[1] = this.rpsGame.getPlayer2();
        return players;
    }

    public void playGame(ServerClient client, String move) {
        this.rpsGame.playGame(client, move);
        if (this.rpsGame.bothMovesSet()) {
            ServerClient player1 = this.getLoggedInUser(this.rpsGame.getPlayer1());
            ServerClient player2 = this.getLoggedInUser(this.rpsGame.getPlayer2());

            String winner = this.rpsGame.getWinner();

            try {
                player1.sendMessage("RESULT", new Result(winner, this.rpsGame.getMove2()));
                player2.sendMessage("RESULT", new Result(winner, this.rpsGame.getMove1()));
            } catch (JsonProcessingException e) {
                System.err.println("Error sending game result");
            }

            this.rpsGame = null;
        }
    }
}
