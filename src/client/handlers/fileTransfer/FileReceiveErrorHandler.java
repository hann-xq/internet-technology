package client.handlers.fileTransfer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.fileTransfer.FileReceiveError;

import java.util.function.Consumer;

public class FileReceiveErrorHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String s) {
        FileReceiveError mes;
        try {
            mes = mapper.readValue(s, FileReceiveError.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing file receive error message");
            return;
        }

        if (mes.code() == 1000) {
            System.out.println("ERROR: No transfer with such details");
        }
        if (mes.code() == 6000) {
            System.out.println("ERROR: Not logged in");
        }
    }
}
