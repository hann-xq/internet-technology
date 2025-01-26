package server.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.login.Enter;
import messages.login.EnterResp;
import messages.login.Joined;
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
    @Override
    public void handle(String message) {
        Enter enterMessage;

        try {
            enterMessage = mapper.readValue(message, Enter.class);
        } catch (JsonProcessingException e) {
            this.client.sendMessage("PARSE_ERROR");
            return;
        }

        String username = enterMessage.username();

        try {
            if (this.server.alreadyLoggedIn(this.client)) {
                this.client.sendMessage("ENTER_RESP", new EnterResp("ERROR", 5002));
                return;
            }

            if (!isValidUsername(username)) {
                this.client.sendMessage("ENTER_RESP", new EnterResp("ERROR", 5001));
                return;
            }

            if (server.usernameExists(username)) {
                this.client.sendMessage("ENTER_RESP", new EnterResp("ERROR", 5000));
                return;
            }

            this.client.sendMessage("ENTER_RESP", new EnterResp("OK", null));
            this.client.setUsername(username);
            sendJoinedMessage();
            this.server.addLoggedInUser(username, this.client);
            this.client.startPingThread();
        } catch (JsonProcessingException e) {
            System.err.println("Error serializing enter response message: " + e.getMessage());
        }
    }

    private void sendJoinedMessage() {
        Set<String> allUsers = this.server.getLoggedInUsers();

        for (String username : allUsers) {
            try {
                ServerClient client = this.server.getLoggedInUser(username);
                client.sendMessage("JOINED", new Joined(this.client.getUsername()));
            } catch (JsonProcessingException e) {
                System.err.println("Error serializing joined message: " + e.getMessage());
            }
        }
    }
}
