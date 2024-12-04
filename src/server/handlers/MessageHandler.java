package server.handlers;

import server.Server;
import server.ServerClient;

import java.io.PrintWriter;

public abstract class MessageHandler {
    protected final ServerClient client;

    protected MessageHandler(ServerClient client) {
        this.client = client;
    }

    public abstract void handle(String message);
}
