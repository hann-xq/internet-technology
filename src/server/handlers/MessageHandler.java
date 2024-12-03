package server.handlers;

import server.Server;

import java.io.PrintWriter;

public abstract class MessageHandler {
    protected final PrintWriter writer;

    protected MessageHandler(PrintWriter writer) {
        this.writer = writer;
    }

    public abstract void handle(String message);
}
