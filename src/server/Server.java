package server;

import com.fasterxml.jackson.core.JsonProcessingException;
import fileTransferUtils.FileTransferUtil;
import messages.fileTransfer.Transfer;
import messages.login.Ready;
import messages.rpsGame.GameError;
import messages.rpsGame.Result;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Server {
    private final static int SERVER_PORT = 1337;
    private final static String SERVER_VERSION = "1.6.0";
    private final ConcurrentHashMap<String, SocketPair> socketsMap = new ConcurrentHashMap<>();
    private ServerSocket serverSocket;
    private ServerSocket fileTransferSocket;
    private ConcurrentHashMap<String, ServerClient> loggedInUsers;
    private RPSGame rpsGame = null;
    private ArrayList<Transfer> fileTransfersRequests;
    private HashMap<UUID, Transfer> transfers;

    public Server() {
        ConcurrentHashMap<String, ServerClient> map = new ConcurrentHashMap<>();
        this.loggedInUsers = map;
        this.fileTransfersRequests = new ArrayList<>();
        this.transfers = new HashMap<>();
    }

    public static void main(String[] args) {
        new Server().run();
    }

    public void run() {
        startConnection();
        startFileTransferThread();

        while (true) {
            try {
                Socket socket = serverSocket.accept();
                ServerClient client = new ServerClient(socket, this);
                client.sendMessage("READY", new Ready(SERVER_VERSION));
            } catch (IOException e) {
                System.err.println("Could not serialize ready message");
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

    public void openFileTransferSocket() {
        try {
            this.fileTransferSocket = new ServerSocket(1338);
            System.out.println("Opening file transfer socket on port 1338");
        } catch (IOException e) {
            System.err.println("Could not listen on port: " + 1338);
        }
    }

    public void startFileTransferThread() {
        openFileTransferSocket();

        new Thread(() -> {
            while (true) {
                try {
                    Socket socket = this.fileTransferSocket.accept();
                    System.out.println("Accepted file connection");
                    handleFileTransfer(socket);
                } catch (IOException e) {
                    System.err.println("Could not accept socket");
                }
            }
        }, "File Transfer Thread").start();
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

    public void addNewTransferRequest(Transfer request) {
        this.fileTransfersRequests.add(request);
    }

    public Transfer removeTransferRequest(String sender, String receiver, String filename) {
        for (Transfer t : this.fileTransfersRequests) {
            if (t.sender().equals(sender) && t.receiver().equals(receiver) && t.filepath().equals(FileTransferUtil.getFileName(filename))) {
                this.fileTransfersRequests.remove(t);
                return t;
            }
        }
        return null;
    }

    public String getFilePathFromRequest(String sender, String receiver, String filename) {
        for (Transfer t : this.fileTransfersRequests) {
            if (t.sender().equals(sender) && t.receiver().equals(receiver) && t.filepath().equals(FileTransferUtil.getFileName(filename))) {
                return t.filepath();
            }
        }
        return null;
    }

    public String getChecksumFromRequest(String sender, String receiver, String filename) {
        for (Transfer t : this.fileTransfersRequests) {
            if (t.sender().equals(sender) && t.receiver().equals(receiver) && t.filepath().equals(FileTransferUtil.getFileName(filename))) {
                return t.checksum();
            }
        }
        return null;
    }

    public void acceptTransferRequest(UUID uuid, String sender, String receiver, String filename) {
        Transfer t = removeTransferRequest(sender, receiver, filename);
        this.transfers.put(uuid, t);
    }

    public boolean validTransferRequest(String sender, String receiver, String filename) {
        for (Transfer t : this.fileTransfersRequests) {
            if ((t.sender().equals(sender) && t.receiver().equals(receiver) && t.filepath().equals(filename))) {
                return true;
            }
        }
        return false;
    }

    public void addToSocketMap(String uuid) {
        this.socketsMap.put(uuid, new SocketPair());
    }

    public void handleFileTransfer(Socket clientSocket) {
        new Thread(() -> {
            InputStream is;
            OutputStream os;
            try {
                is = clientSocket.getInputStream();
                int transferType = is.read();

                if (transferType == 's') {
                    handleSender(clientSocket, is);
                } else if (transferType == 'r') {
                    handleReceiver(clientSocket, is);
                } else {
                    System.err.println("Invalid transfer type received.");
                }
            } catch (IOException e) {
                System.err.println("Error trying to open streams");
            }
        }, "Handle socket").start();
    }

    private void handleReceiver(Socket receiverSocket, InputStream is) {
        try {
            byte[] uuidBytes = is.readNBytes(36);
            String uuid = new String(uuidBytes);


            SocketPair socketPair = this.socketsMap.get(uuid);
            socketPair.setReceiver(receiverSocket);
            System.out.println("Receiver registered with UUID: " + uuid);

            synchronized (socketPair) {
                while (socketPair.getSender() == null) {
                    socketPair.wait();
                }
            }

            // Find the sender associated with the UUID
            Socket senderSocket = socketPair.getSender();

            InputStream senderInputStream = senderSocket.getInputStream();
            OutputStream receiverOutputStream = receiverSocket.getOutputStream();
            senderInputStream.transferTo(receiverOutputStream);

            System.out.println("File transfer successful for UUID: " + uuid);

            senderSocket.close();
            receiverSocket.close();
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
    }

    private void handleSender(Socket senderSocket, InputStream is) {
        try {
            byte[] uuidBytes = is.readNBytes(36);
            String uuid = new String(uuidBytes);

            SocketPair socketPair = this.socketsMap.get(uuid);
            socketPair.setSender(senderSocket);
            System.out.println("Sender registered with UUID: " + uuid);

            synchronized (socketPair) {
                socketPair.notify();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
