package client.handlers.fileTransfer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.fileTransfer.FileTransferAbort;

import java.util.function.Consumer;

public class FileTransferAbortHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String s) {
        FileTransferAbort mes;
        try {
            mes = mapper.readValue(s, FileTransferAbort.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing file transfer abort: " + e.getMessage());
            return;
        }

        System.out.println("File transfer request DENIED. Abort sending file " + mes.filename() + " to " + mes.receiver());
    }
}
