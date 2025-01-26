package protocoltests.protocol.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import messages.*;
import messages.broadcast.Broadcast;
import messages.broadcast.BroadcastReq;
import messages.broadcast.BroadcastResp;
import messages.directMessage.Direct;
import messages.directMessage.DirectReq;
import messages.directMessage.DirectResp;
import messages.list.List;
import messages.list.ListResp;
import messages.login.Enter;
import messages.login.EnterResp;
import messages.login.Joined;
import messages.login.Ready;
import messages.rpsGame.*;
import protocoltests.protocol.messages.ParseError;
import protocoltests.protocol.messages.Ping;
import protocoltests.protocol.messages.Pong;

import java.util.HashMap;
import java.util.Map;

public class Utils {

    private final static ObjectMapper mapper = new ObjectMapper();
    private final static Map<Class<?>, String> objToNameMapping = new HashMap<>();
    static {
        objToNameMapping.put(Enter.class, "ENTER");
        objToNameMapping.put(EnterResp.class, "ENTER_RESP");
        objToNameMapping.put(BroadcastReq.class, "BROADCAST_REQ");
        objToNameMapping.put(BroadcastResp.class, "BROADCAST_RESP");
        objToNameMapping.put(Broadcast.class, "BROADCAST");
        objToNameMapping.put(Joined.class, "JOINED");
        objToNameMapping.put(ParseError.class, "PARSE_ERROR");
        objToNameMapping.put(Pong.class, "PONG");
        objToNameMapping.put(PongError.class, "PONG_ERROR");
        objToNameMapping.put(Ready.class, "READY");
        objToNameMapping.put(Ping.class, "PING");
        objToNameMapping.put(List.class, "LIST");
        objToNameMapping.put(ListResp.class, "LIST_RESP");
        objToNameMapping.put(DirectReq.class, "DIRECT_REQ");
        objToNameMapping.put(DirectResp.class, "DIRECT_RESP");
        objToNameMapping.put(Direct.class, "DIRECT");
        objToNameMapping.put(StartGameReq.class, "START_GAME_REQ");
        objToNameMapping.put(StartGameResp.class, "START_GAME_RESP");
        objToNameMapping.put(GameStarted.class, "GAME_STARTED");
        objToNameMapping.put(GamePlayReq.class, "GAME_PLAY_REQ");
        objToNameMapping.put(GamePlayResp.class, "GAME_PLAY_RESP");
        objToNameMapping.put(Result.class, "RESULT");
    }

    public static String objectToMessage(Object object) throws JsonProcessingException {
        Class<?> clazz = object.getClass();
        String header = objToNameMapping.get(clazz);
        if (header == null) {
            throw new RuntimeException("Cannot convert this class to a message");
        }
        String body = mapper.writeValueAsString(object);
        return header + " " + body;
    }

    public static <T> T messageToObject(String message) throws JsonProcessingException {
        String[] parts = message.split(" ", 2);
        if (parts.length > 2 || parts.length == 0) {
            throw new RuntimeException("Invalid message");
        }
        String header = parts[0];
        String body = "{}";
        if (parts.length == 2) {
            body = parts[1];
        }
        Class<?> clazz = getClass(header);
        Object obj = mapper.readValue(body, clazz);
        return (T) clazz.cast(obj);
    }

    private static Class<?> getClass(String header) {
        return objToNameMapping.entrySet().stream()
                .filter(e -> e.getValue().equals(header))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Cannot find class belonging to header " + header));
    }
}
