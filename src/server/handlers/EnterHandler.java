package server.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.Enter;
import messages.Joined;
import messages.Status;
import server.Server;
import server.ServerClient;

import java.util.Set;


public class EnterHandler extends MessageHandler {
    private Server server;
    private ObjectMapper mapper = new ObjectMapper();

    public EnterHandler(Server server, ServerClient client) {
        super(client);
        this.server = server;
    }

    public boolean isValidUsername(String username) {
        String regex = "^[a-zA-Z0-9_]{3,14}$";
        return username != null && username.matches(regex);
    }
    //TODO: Implement 5002 Already logged in error
    @Override
    public void handle(String message) {
        Enter enterMessage;

        try {
            enterMessage = mapper.readValue(message, Enter.class);
        } catch (JsonProcessingException e) {
            try {
                this.client.sendMessage("ENTER_RESP", new Status("ERROR", 5001));
            } catch (JsonProcessingException ex) {
                System.err.println("Error serializing enter response message: " + e.getMessage());
            }
            return; //TODO: would this be code smell???
        }

        String username = enterMessage.username();

        try {
            if (!isValidUsername(username)) {
                this.client.sendMessage("ENTER_RESP", new Status("ERROR", 5001));
                return;
            }

            if (server.usernameExists(username)) {
                this.client.sendMessage("ENTER_RESP", new Status("ERROR", 5000));
                return;
            }

            this.client.sendMessage("ENTER_RESP", new Status("OK", null));
            this.client.setUsername(username);
            sendJoinedMessage();
            this.server.addLoggedInUser(this.client);
            this.client.startPingThread();
        } catch (JsonProcessingException e) {
            System.err.println("Error serializing enter response message: " + e.getMessage());
        }
    }

    private void sendJoinedMessage() {
        Set<ServerClient> allUsers = this.server.getLoggedInUsers();

        for (ServerClient user : allUsers) {
            try {
                user.sendMessage("JOINED", new Joined(this.client.getUsername()));
            } catch (JsonProcessingException e) {
                System.err.println("Error serializing joined message: " + e.getMessage());
            }
        }
    }
}
