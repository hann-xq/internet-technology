package protocoltests;

import com.fasterxml.jackson.core.JsonProcessingException;
import messages.login.Enter;
import messages.rpsGame.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import protocoltests.protocol.utils.Utils;

import java.io.*;
import java.net.Socket;
import java.util.Properties;

import static java.time.Duration.ofMillis;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

public class RPSGameTest {
    private final static Properties PROPS = new Properties();

    private Socket socketUser1, socketUser2, socketUser3;
    private BufferedReader inUser1, inUser2, inUser3;
    private PrintWriter outUser1, outUser2, outUser3;
    private final static int MAX_DELTA_ALLOWED_MS = 500;

    @BeforeAll
    static void setupAll() throws IOException {
        InputStream in = UsersListTest.class.getResourceAsStream("testconfig.properties");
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

        socketUser3 = new Socket(PROPS.getProperty("host"), Integer.parseInt(PROPS.getProperty("port")));
        inUser3 = new BufferedReader(new InputStreamReader(socketUser3.getInputStream()));
        outUser3 = new PrintWriter(socketUser3.getOutputStream(), true);
    }

    @AfterEach
    void cleanup() throws IOException {
        socketUser1.close();
        socketUser2.close();
        socketUser3.close();
    }

    @Test
    void WhenRequestingToStartTheGameWithValidUsername_ThenOpposingPlayGetsGameStartedMessage() throws JsonProcessingException {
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

        outUser1.println(Utils.objectToMessage(new StartGameReq("user2")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        StartGameResp resp = Utils.messageToObject(fromUser1);

        System.out.println(resp);

        assertEquals("OK", resp.status());

        String fromUser2 = receiveLineWithTimeout(inUser2);
        GameStarted gameStarted = Utils.messageToObject(fromUser2);

        assertEquals("user1", gameStarted.username());
    }

    @Test
    void WhenRequestingToStartTheGameWithInvalidUsername_ThenReturnError() throws JsonProcessingException {
        receiveLineWithTimeout(inUser1); //ready msg

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter("user1")));
        outUser1.flush();
        receiveLineWithTimeout(inUser1); //OK

        outUser1.println(Utils.objectToMessage(new StartGameReq("user2")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        StartGameResp resp = Utils.messageToObject(fromUser1);

        assertEquals(new StartGameResp("ERROR", 4000, null, null), resp);
    }

    @Test
    void WhenNotLoggedInUserRequestGame_ThenReturnError() throws JsonProcessingException {
        receiveLineWithTimeout(inUser1); //ready msg
        receiveLineWithTimeout(inUser2); //ready msg

        // Connect user2
        outUser2.println(Utils.objectToMessage(new Enter("user2")));
        outUser2.flush();
        receiveLineWithTimeout(inUser2); //OK

        outUser1.println(Utils.objectToMessage(new StartGameReq("user2")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        StartGameResp resp = Utils.messageToObject(fromUser1);

        assertEquals(new StartGameResp("ERROR", 6000, null, null), resp);
    }

    @Test
    void WhenRequestToStartGameWhileAGameIsPlaying_ThenReturnsError() throws JsonProcessingException {
        receiveLineWithTimeout(inUser1); //ready msg
        receiveLineWithTimeout(inUser2); //ready msg
        receiveLineWithTimeout(inUser3); //ready msg

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter("user1")));
        outUser1.flush();
        receiveLineWithTimeout(inUser1); //OK

        // Connect user2
        outUser2.println(Utils.objectToMessage(new Enter("user2")));
        outUser2.flush();
        receiveLineWithTimeout(inUser2); //OK
        receiveLineWithTimeout(inUser1); //JOINED

        // Connect user3
        outUser3.println(Utils.objectToMessage(new Enter("user3")));
        outUser3.flush();
        receiveLineWithTimeout(inUser3);
        receiveLineWithTimeout(inUser1); //JOINED
        receiveLineWithTimeout(inUser2); //JOINED

        outUser1.println(Utils.objectToMessage(new StartGameReq("user2")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        StartGameResp resp = Utils.messageToObject(fromUser1);

        assertEquals("OK", resp.status());

        String fromUser2 = receiveLineWithTimeout(inUser2);
        GameStarted gameStarted = Utils.messageToObject(fromUser2);

        assertEquals("user1", gameStarted.username());

        outUser3.println(Utils.objectToMessage(new StartGameReq("user2")));
        outUser3.flush();

        String fromUser3 = receiveLineWithTimeout(inUser3);
        StartGameResp respFromUser3 = Utils.messageToObject(fromUser3);

        assertEquals(new StartGameResp("ERROR", 2000, "user1", "user2"), respFromUser3);
    }

    @Test
    void WhenMakingAMoveWithValidMove_ThenReturnsOKAndResultWithCorrectWinner() throws JsonProcessingException {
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

        // Start game request
        outUser1.println(Utils.objectToMessage(new StartGameReq("user2")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        StartGameResp resp = Utils.messageToObject(fromUser1);

        assertEquals("OK", resp.status());

        String fromUser2 = receiveLineWithTimeout(inUser2);
        GameStarted gameStarted = Utils.messageToObject(fromUser2);

        assertEquals("user1", gameStarted.username());

        // Both players make a move
        outUser1.println(Utils.objectToMessage(new GamePlayReq("r")));
        outUser1.flush();

        String moveUser1 = receiveLineWithTimeout(inUser1);
        GamePlayResp respFromUser1 = Utils.messageToObject(moveUser1);

        assertEquals("OK", respFromUser1.status());

        outUser2.println(Utils.objectToMessage(new GamePlayReq("s")));
        outUser2.flush();

        String moveUser2 = receiveLineWithTimeout(inUser2);
        GamePlayResp respFromUser2 = Utils.messageToObject(moveUser2);

        assertEquals("OK", respFromUser2.status());

        String resultUser1 = receiveLineWithTimeout(inUser1);
        Result resul1 = Utils.messageToObject(resultUser1);
        String resultUser2 = receiveLineWithTimeout(inUser2);
        Result resul2 = Utils.messageToObject(resultUser2);

        assertEquals(new Result("user1","s"), resul1);
        assertEquals(new Result("user1","r"), resul2);
    }

    @Test
    void WhenBothPlayersMakeTheSameMoves_ThenReturnsOKAndCorrectResult() throws JsonProcessingException {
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

        // Start game request
        outUser1.println(Utils.objectToMessage(new StartGameReq("user2")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        StartGameResp resp = Utils.messageToObject(fromUser1);

        assertEquals("OK", resp.status());

        String fromUser2 = receiveLineWithTimeout(inUser2);
        GameStarted gameStarted = Utils.messageToObject(fromUser2);

        assertEquals("user1", gameStarted.username());

        // Both players make a move
        outUser1.println(Utils.objectToMessage(new GamePlayReq("r")));
        outUser1.flush();

        String moveUser1 = receiveLineWithTimeout(inUser1);
        GamePlayResp respFromUser1 = Utils.messageToObject(moveUser1);

        assertEquals("OK", respFromUser1.status());

        outUser2.println(Utils.objectToMessage(new GamePlayReq("r")));
        outUser2.flush();

        String moveUser2 = receiveLineWithTimeout(inUser2);
        GamePlayResp respFromUser2 = Utils.messageToObject(moveUser2);

        assertEquals("OK", respFromUser2.status());

        String resultUser1 = receiveLineWithTimeout(inUser1);
        Result resul1 = Utils.messageToObject(resultUser1);
        String resultUser2 = receiveLineWithTimeout(inUser2);
        Result resul2 = Utils.messageToObject(resultUser2);

        assertEquals(new Result(null,"r"), resul1);
        assertEquals(new Result(null,"r"), resul2);
    }

    @Test
    void WhenTryingToMakeAMoveTwice_ThenReturnsError() throws JsonProcessingException {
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

        // Start game request
        outUser1.println(Utils.objectToMessage(new StartGameReq("user2")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        StartGameResp resp = Utils.messageToObject(fromUser1);

        assertEquals("OK", resp.status());

        String fromUser2 = receiveLineWithTimeout(inUser2);
        GameStarted gameStarted = Utils.messageToObject(fromUser2);

        assertEquals("user1", gameStarted.username());

        // Make a move
        outUser1.println(Utils.objectToMessage(new GamePlayReq("r")));
        outUser1.flush();

        String moveUser1 = receiveLineWithTimeout(inUser1);
        GamePlayResp respFromUser1 = Utils.messageToObject(moveUser1);

        assertEquals("OK", respFromUser1.status());

        outUser1.println(Utils.objectToMessage(new GamePlayReq("s")));
        outUser1.flush();

        String secondMoveUser1 = receiveLineWithTimeout(inUser1);
        GamePlayResp secondRespFromUser1 = Utils.messageToObject(secondMoveUser1);

        assertEquals(new GamePlayResp("ERROR", 2002), secondRespFromUser1);
    }

    @Test
    void WhenMakingAMoveWithInvalidMove_ThenReturnsError() throws JsonProcessingException {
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

        // Start game request
        outUser1.println(Utils.objectToMessage(new StartGameReq("user2")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        StartGameResp resp = Utils.messageToObject(fromUser1);

        assertEquals("OK", resp.status());

        String fromUser2 = receiveLineWithTimeout(inUser2);
        GameStarted gameStarted = Utils.messageToObject(fromUser2);

        assertEquals("user1", gameStarted.username());

        // Make a move
        outUser1.println(Utils.objectToMessage(new GamePlayReq("x")));
        outUser1.flush();

        String moveUser1 = receiveLineWithTimeout(inUser1);
        GamePlayResp respFromUser1 = Utils.messageToObject(moveUser1);

        assertEquals(new GamePlayResp("ERROR", 2003), respFromUser1);
    }

    @Test
    void WhenMakingAMoveWhileNotInGame_ThenReturnsError() throws JsonProcessingException {
        receiveLineWithTimeout(inUser1); //ready msg
        receiveLineWithTimeout(inUser2); //ready msg
        receiveLineWithTimeout(inUser3); //ready msg

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter("user1")));
        outUser1.flush();
        receiveLineWithTimeout(inUser1); //OK

        // Connect user2
        outUser2.println(Utils.objectToMessage(new Enter("user2")));
        outUser2.flush();
        receiveLineWithTimeout(inUser2); //OK
        receiveLineWithTimeout(inUser1); //JOINED

        // Connect user3
        outUser3.println(Utils.objectToMessage(new Enter("user3")));
        outUser3.flush();
        receiveLineWithTimeout(inUser3);
        receiveLineWithTimeout(inUser1); //JOINED
        receiveLineWithTimeout(inUser2); //JOINED

        // Start game between user1 and user2
        outUser1.println(Utils.objectToMessage(new StartGameReq("user2")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        StartGameResp resp = Utils.messageToObject(fromUser1);

        assertEquals("OK", resp.status());

        String fromUser2 = receiveLineWithTimeout(inUser2);
        GameStarted gameStarted = Utils.messageToObject(fromUser2);

        assertEquals("user1", gameStarted.username());

        // User3 tries to make a move
        outUser3.println(Utils.objectToMessage(new GamePlayReq("r")));
        outUser3.flush();

        String moveUser3 = receiveLineWithTimeout(inUser3);
        GamePlayResp respFromUser3 = Utils.messageToObject(moveUser3);

        assertEquals(new GamePlayResp("ERROR", 2004), respFromUser3);
    }

    @Test
    void WhenTryingToMakeAMoveWhileNotLoggedIn_ThenReturnsError() throws JsonProcessingException {
        receiveLineWithTimeout(inUser1); //ready msg
        receiveLineWithTimeout(inUser2); //ready msg
        receiveLineWithTimeout(inUser3); //ready msg

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter("user1")));
        outUser1.flush();
        receiveLineWithTimeout(inUser1); //OK

        // Connect user2
        outUser2.println(Utils.objectToMessage(new Enter("user2")));
        outUser2.flush();
        receiveLineWithTimeout(inUser2); //OK
        receiveLineWithTimeout(inUser1); //JOINED

        // Start game between user1 and user2
        outUser1.println(Utils.objectToMessage(new StartGameReq("user2")));
        outUser1.flush();

        String fromUser1 = receiveLineWithTimeout(inUser1);
        StartGameResp resp = Utils.messageToObject(fromUser1);

        assertEquals("OK", resp.status());

        String fromUser2 = receiveLineWithTimeout(inUser2);
        GameStarted gameStarted = Utils.messageToObject(fromUser2);

        assertEquals("user1", gameStarted.username());

        // User3 tries to make a move
        outUser3.println(Utils.objectToMessage(new GamePlayReq("r")));
        outUser3.flush();

        String moveUser3 = receiveLineWithTimeout(inUser3);
        GamePlayResp respFromUser3 = Utils.messageToObject(moveUser3);

        assertEquals(new GamePlayResp("ERROR", 6000), respFromUser3);
    }

    private String receiveLineWithTimeout(BufferedReader reader) {
        return assertTimeoutPreemptively(ofMillis(MAX_DELTA_ALLOWED_MS), reader::readLine);
    }
}
