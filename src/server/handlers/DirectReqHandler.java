package server.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.Direct;
import messages.DirectReq;
import messages.DirectResp;
import server.Server;
import server.ServerClient;

public class DirectReqHandler extends MessageHandler {
    private Server server;
    private ObjectMapper mapper = new ObjectMapper();

    public DirectReqHandler(Server server, ServerClient client) {
        super(client);
        this.server = server;
    }

    @Override
    public void handle(String s) {
        DirectReq directReq;
        try {
            directReq = mapper.readValue(s, DirectReq.class);
        } catch (JsonProcessingException e) {
            this.client.sendMessage("PARSE_ERROR");
            return;
        }

        String recipientUsername = directReq.username();
        String message = directReq.message();
        if (errorCheck(recipientUsername)) {
            sendDirectMessage(recipientUsername, message);
        }
    }

    private boolean errorCheck(String recipient) {
        try {
            if (this.server.usernameExists(this.client.getUsername())) {
                if (this.server.usernameExists(recipient)) {
                    this.client.sendMessage("DIRECT_RESP", new DirectResp("OK", null));
                    return true;
                }
                else {
                    this.client.sendMessage("DIRECT_RESP", new DirectResp("ERROR", 4000));
                    return false;
                }
            } else {
                this.client.sendMessage("DIRECT_RESP", new DirectResp("ERROR", 6000));
                return false;
            }
        } catch (JsonProcessingException e) {
            System.err.println("Error sending direct response message: " + e.getMessage());
        }
        return false;
    }

    public void sendDirectMessage(String username, String message) {
        ServerClient recipient = this.server.getLoggedInUser(username);
        try {
            recipient.sendMessage("DIRECT", new Direct(this.client.getUsername(), message));
        } catch (JsonProcessingException e) {
            System.err.println("Error sending direct response message: " + e.getMessage());
        }
    }
}
