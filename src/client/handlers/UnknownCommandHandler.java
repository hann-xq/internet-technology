package client.handlers;

import java.util.function.Consumer;

public class UnknownCommandHandler implements Consumer<String> {

    @Override
    public void accept(String s) {
        System.out.println("Unknown command: " + s + ". Please try again.");
    }
}
