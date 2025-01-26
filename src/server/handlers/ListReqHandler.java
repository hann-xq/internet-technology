package server.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import messages.list.List;
import messages.list.ListResp;
import server.Server;
import server.ServerClient;

import java.util.ArrayList;

public class ListReqHandler extends MessageHandler{
    private Server server;

    public ListReqHandler(Server server, ServerClient client) {
        super(client);
        this.server = server;
    }

    @Override
    public void handle(String message) {
        try {
            if (this.server.usernameExists(this.client.getUsername())) {
                ArrayList<String> users = new ArrayList<>(this.server.getLoggedInUsers());
                this.client.sendMessage("LIST", new List(users));
            } else {
                this.client.sendMessage("LIST_RESP", new ListResp("ERROR", 6000));
            }
        } catch (JsonProcessingException e) {
            System.err.println("Error sending list response message: " + e.getMessage());
        }
    }
}
