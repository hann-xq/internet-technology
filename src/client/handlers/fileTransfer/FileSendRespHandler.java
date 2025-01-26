package client.handlers.fileTransfer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.fileTransfer.FileSendResp;

import java.util.function.Consumer;

public class FileSendRespHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String s) {
        FileSendResp resp;
        try {
            resp = mapper.readValue(s, FileSendResp.class);
        } catch (JsonProcessingException e) {
            System.err.println("Error parsing file send response");
            return;
        }

        if (resp.status().equals("ERROR")) {
            System.out.println(parseErrorCode(resp.code()));
        }
    }

    private String parseErrorCode(int code) {
        if (code == 4000) {
            return "ERROR: No user with such username";
        }
        if (code == 6000) {
            return "ERROR: Not logged in";
        }
        return "Unknown error";
    }
}
