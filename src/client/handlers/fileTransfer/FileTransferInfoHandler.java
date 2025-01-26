package client.handlers.fileTransfer;

import client.Client;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.fileTransfer.FileTransferInfo;

import java.io.IOException;
import java.util.function.Consumer;

public class FileTransferInfoHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();
    private Client client;

    public FileTransferInfoHandler(Client client) {
        this.client = client;
    }

    @Override
    public void accept(String s) {
        FileTransferInfo fileTransferInfo;
        try {
            fileTransferInfo = mapper.readValue(s, FileTransferInfo.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing file transfer info message");
            return;
        }

        try {
            this.client.openSocketForFileTransfer();
        } catch (IOException e) {
            System.err.println("Error opening socket for file transfer info");
        }
        this.client.downloadFile(fileTransferInfo);
    }
}
