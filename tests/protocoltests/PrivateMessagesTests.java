package protocoltests;

import messages.directMessage.Direct;
import messages.directMessage.DirectReq;
import messages.directMessage.DirectResp;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import messages.login.Enter;
import protocoltests.protocol.utils.Utils;

import java.io.*;
import java.net.Socket;
import java.util.Properties;

import static java.time.Duration.ofMillis;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

public class PrivateMessagesTests {
    private final static Properties PROPS = new Properties();

    private Socket socketUser1, socketUser2;
    private BufferedReader inUser1, inUser2;
    private PrintWriter outUser1, outUser2;

    private final static int MAX_DELTA_ALLOWED_MS = 500;

    @BeforeAll
    static void setupAll() throws IOException {
        InputStream in = PrivateMessagesTests.class.getResourceAsStream("testconfig.properties");
        PROPS.load(in);
        in.close();
    }

    @BeforeEach
    void setup() throws IOException {
        socketUser1 = new Socket(PROPS.getProperty("host"), Integer.parseInt(PROPS.getProperty("port")));
        inUser1 = new BufferedReader(new InputStreamReader(socketUser1.getInputStream()));
        outUser1 = new PrintWriter(socketUser1.getOutputStream(), true);

        socketUser2 = new Socket(PROPS.getProperty("host"), Integer.parseInt(PROPS.getProperty("port")));
        inUser2 = new BufferedReader(new InputStreamReader(socketUser2.getInputStream()));
        outUser2 = new PrintWriter(socketUser2.getOutputStream(), true);
    }

    @AfterEach
    void cleanup() throws IOException {
        socketUser1.close();
        socketUser2.close();
    }

    @Test
    void WhenLoggedInUserSendDirectMessage_ThenReceivedMessage() throws IOException {
        receiveLineWithTimeout(inUser1); //ready msg
        receiveLineWithTimeout(inUser2); //ready msg

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter("user1")));
        outUser1.flush();
        receiveLineWithTimeout(inUser1); //OK

        // Connect user2
        outUser2.println(Utils.objectToMessage(new Enter("user2")));
        outUser2.flush();
        receiveLineWithTimeout(inUser2); //OK
        receiveLineWithTimeout(inUser1); //JOINED

        outUser1.println(Utils.objectToMessage(new DirectReq("user2", "hello")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        DirectResp directResp = Utils.messageToObject(fromUser1);

        assertEquals("OK", directResp.status());

        String fromUser2 = receiveLineWithTimeout(inUser2);
        Direct direct = Utils.messageToObject(fromUser2);

        assertEquals(new Direct("user1", "hello"), direct);
    }

    @Test
    void WhenNotLoggedInUserSendDirectMessage_ThenReturnsError() throws IOException {
        receiveLineWithTimeout(inUser1); //ready msg
        receiveLineWithTimeout(inUser2); //ready msg

        // Connect user2
        outUser2.println(Utils.objectToMessage(new Enter("user2")));
        outUser2.flush();
        receiveLineWithTimeout(inUser2); //OK

        outUser1.println(Utils.objectToMessage(new DirectReq("user2", "hello")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        DirectResp directResp = Utils.messageToObject(fromUser1);

        assertEquals(new DirectResp("ERROR", 6000), directResp);
    }

    @Test
    void WhenSendingDirectMessageToUnknownUsername_ThenReturnsError() throws IOException {
        receiveLineWithTimeout(inUser1); //ready msg
        receiveLineWithTimeout(inUser2); //ready msg

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter("user1")));
        outUser1.flush();
        receiveLineWithTimeout(inUser1); //OK

        outUser1.println(Utils.objectToMessage(new DirectReq("user2", "hello")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        DirectResp directResp = Utils.messageToObject(fromUser1);

        assertEquals(new DirectResp("ERROR", 4000), directResp);
    }

    private String receiveLineWithTimeout(BufferedReader reader) {
        return assertTimeoutPreemptively(ofMillis(MAX_DELTA_ALLOWED_MS), reader::readLine);
    }
}
