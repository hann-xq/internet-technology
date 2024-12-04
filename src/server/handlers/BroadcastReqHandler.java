package server.handlers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.Broadcast;
import messages.BroadcastReq;
import messages.Enter;
import server.Server;
import server.ServerClient;

import java.io.PrintWriter;
import java.util.Set;

public class BroadcastReqHandler extends MessageHandler {
    private Server server;
    private ObjectMapper mapper = new ObjectMapper();

    public BroadcastReqHandler(Server server, ServerClient client) {
        super(client);
        this.server = server;
    }

    @Override
    public void handle(String message) {
        BroadcastReq broadcastReq;
        try {
            broadcastReq = mapper.readValue(message, BroadcastReq.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing broadcast request message: " + e.getMessage());
            return;
        }

        Set<ServerClient> allUsers = this.server.getConnectedUsers();

        for (ServerClient user : allUsers) {
            user.sendMessage("BROADCAST", new Broadcast(this.client.u));
        }
    }
}
