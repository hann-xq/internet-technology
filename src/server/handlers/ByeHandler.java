package server.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import messages.Left;
import messages.login.ByeResp;
import server.Server;
import server.ServerClient;

import java.util.Set;

public class ByeHandler extends MessageHandler {
    private Server server;

    public ByeHandler(Server server, ServerClient client) {
        super(client);
        this.server = server;
    }

    @Override
    public void handle(String message) {
        try {
            this.client.sendMessage("BYE_RESP", new ByeResp("OK"));
        } catch (JsonProcessingException e) {
            System.err.println("Error sending bye response message");
        }
        this.client.stopPingThread();
        this.server.removeLoggedInUser(this.client.getUsername());
        Set<String> users = this.server.getLoggedInUsers();
        for (String user : users) {
            try {
                this.server.getLoggedInUser(user).sendMessage("LEFT", new Left(this.client.getUsername()));
            } catch (JsonProcessingException e) {
                System.err.println("Error sending left response message");
            }
        }
    }
}
