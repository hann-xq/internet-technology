package client.handlers.list;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.list.List;

import java.util.ArrayList;
import java.util.function.Consumer;

public class ListHandler implements Consumer<String> {
    private ObjectMapper mapper = new ObjectMapper();

    @Override
    public void accept(String s) {
        List list = null;
        try {
            list = mapper.readValue(s, List.class);
        } catch (JsonProcessingException e) {
            System.err.println("Deserializing list message failed");
        }

        assert list != null;
        ArrayList<String> users = list.users();

        System.out.println("\nList of all logged in users:");
        for (String user : users) {
            System.out.println(user);
        }
    }
}
