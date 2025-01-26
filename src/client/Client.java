package client;

import client.handlers.JoinedHandler;
import client.handlers.LeftHandler;
import client.handlers.ParseErrorHandler;
import client.handlers.UnknownCommandHandler;
import client.handlers.broadcast.BroadcastHandler;
import client.handlers.broadcast.BroadcastRespHandler;
import client.handlers.directMessage.DirectHandler;
import client.handlers.directMessage.DirectRespHandler;
import client.handlers.fileTransfer.*;
import client.handlers.list.ListHandler;
import client.handlers.rpsGame.GamePlayRespHandler;
import client.handlers.rpsGame.GameStartedHandler;
import client.handlers.rpsGame.ResultHandler;
import client.handlers.rpsGame.StartGameRespHandler;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import fileTransferUtils.ChecksumUtil;
import fileTransferUtils.FileTransferUtil;
import messages.broadcast.BroadcastReq;
import messages.directMessage.DirectReq;
import messages.fileTransfer.*;
import messages.login.Enter;
import messages.login.EnterResp;
import messages.rpsGame.GamePlayReq;
import messages.rpsGame.StartGameReq;

import java.io.*;
import java.net.Socket;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Scanner;
import java.util.function.Consumer;

public class Client {
    private final static String SERVER_ADDRESS = "127.0.0.1";
    private final static int SERVER_PORT = 1337;
    private final ObjectMapper mapper = new ObjectMapper();
    Scanner scanner = new Scanner(System.in);
    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;
    private HashMap<String, Consumer<String>> messageConsumers = new HashMap<>();
    private String username;
    private Socket fileTransferSocket;
    private TransferRequest transferRequest;

    public Client() {
        createMessageConsumer();
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        new Client().run();
    }

    public void run() throws IOException, InterruptedException {
        startConnection();
        System.out.println(reader.readLine()); // wait for READY message
        logIn();
        startServerResponseThread();
        printMenu();

        // Read messages from the console and send to the server
        String userInput;
        while (true) {
            userInput = scanner.nextLine();
            processClientRequest(userInput);
        }
    }

    public void startConnection() throws IOException {
        this.socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
        InputStream is = socket.getInputStream();
        OutputStream os = socket.getOutputStream();
        this.reader = new BufferedReader(new InputStreamReader(is));
        this.writer = new PrintWriter(os);
    }

    public void openSocketForFileTransfer() throws IOException {
        this.fileTransferSocket = new Socket(SERVER_ADDRESS, 1338);
    }

    public void startServerResponseThread() {
        new Thread(() -> {
            try {
                String serverResponse;
                while ((serverResponse = reader.readLine()) != null) {
                    processServerResponse(serverResponse);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }, "Server Response").start();
    }

    public void processServerResponse(String serverResponse) throws IOException {
        String[] splitStrings = serverResponse.split(" ", 2);
        String header = splitStrings[0];
        String body = serverResponse.length() > header.length() ? splitStrings[1] : "";

        if (messageConsumers.containsKey(header)) {
            Consumer<String> consumer = messageConsumers.get(header);
            consumer.accept(body);
        }
    }

    public void processClientRequest(String userInput) throws IOException {
        if (userInput.startsWith("/bye")) {
            sendMessage("BYE");
            System.exit(0);
        }
        if (userInput.startsWith("/help")) {
            printMenu();
        }
        if (userInput.startsWith("@all")) {
            String body = userInput.substring("@all ".length());
            sendMessage("BROADCAST_REQ", new BroadcastReq(body));
        }
        if (userInput.startsWith("/list")) {
            sendMessage("LIST_REQ");
        }
        if (userInput.startsWith("direct@")) {
            String body = userInput.substring("direct@ ".length());
            String[] splitStrings = body.split(" ", 2);
            String username = splitStrings[0];
            String message = splitStrings[1];
            sendMessage("DIRECT_REQ", new DirectReq(username, message));
        }
        if (userInput.startsWith("/game")) {
            String[] splitStrings = userInput.split(" ", 2);
            String body = splitStrings[1];
            sendMessage("START_GAME_REQ", new StartGameReq(body));
        }
        if (userInput.startsWith("/rps")) {
            String[] splitStrings = userInput.split(" ", 2);
            String body = splitStrings[1];
            sendMessage("GAME_PLAY_REQ", new GamePlayReq(body));
        }
        if (userInput.startsWith("/accept")) {
            sendMessage("FILE_RECEIVE_RESP", new FileReceiveResp("ACCEPTED", transferRequest.sender(), transferRequest.filename()));
        }
        if (userInput.startsWith("/deny")) {
            sendMessage("FILE_RECEIVE_RESP", new FileReceiveResp("DENIED", transferRequest.sender(), transferRequest.filename()));
        }
        if (userInput.startsWith("/file")) {
            String[] splitStrings = userInput.split(" ", 3);
            String receiverUsername = splitStrings[1];
            String filePath = splitStrings[2];
            sendMessage("FILE_SEND_REQ", new FileSendReq(receiverUsername, filePath, getChecksum(filePath)));
        }

    }

    public void sendMessage(String command, Object message) throws JsonProcessingException {
        this.writer.println(command + " " + this.mapper.writeValueAsString(message));
        this.writer.flush();
    }

    public void sendMessage(String command) {
        this.writer.println(command);
        this.writer.flush();
    }

    public void logIn() {
        boolean isLoggedIn = false;
        while (!isLoggedIn) {
            System.out.println("Enter your username to log in: ");
            String username = scanner.nextLine();
            try {
                sendMessage("ENTER", new Enter(username));

                String response = reader.readLine();
                String responseStatus = response.split(" ", 2)[1];
                EnterResp sm = mapper.readValue(responseStatus, EnterResp.class);

                if (sm.status().equals("OK")) {
                    isLoggedIn = true;
                    this.username = username;
                } else {
                    System.out.println(parseErrorCode(sm.code()));
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        System.out.println("Log in successful.");
    }

    private void createMessageConsumer() {
        messageConsumers.put("PING", response -> {
            sendMessage("PONG");
        });
        messageConsumers.put("BROADCAST", new BroadcastHandler());
        messageConsumers.put("BROADCAST_RESP", new BroadcastRespHandler());
        messageConsumers.put("JOINED", new JoinedHandler());
        messageConsumers.put("LEFT", new LeftHandler());
        messageConsumers.put("UNKNOWN_COMMAND", new UnknownCommandHandler());
        messageConsumers.put("PARSE_ERROR", new ParseErrorHandler());
        messageConsumers.put("LIST", new ListHandler());
        messageConsumers.put("DIRECT_RESP", new DirectRespHandler());
        messageConsumers.put("DIRECT", new DirectHandler());
        messageConsumers.put("START_GAME_RESP", new StartGameRespHandler());
        messageConsumers.put("GAME_STARTED", new GameStartedHandler());
        messageConsumers.put("GAME_PLAY_RESP", new GamePlayRespHandler());
        messageConsumers.put("RESULT", new ResultHandler(this));
        messageConsumers.put("FILE_SEND_RESP", new FileSendRespHandler());
        messageConsumers.put("FILE_RECEIVE_REQ", new FileReceiveReqHandler(this));
        messageConsumers.put("FILE_TRANSFER_START", new FileTransferStartHandler(this));
        messageConsumers.put("FILE_TRANSFER_ABORT", new FileTransferAbortHandler());
        messageConsumers.put("FILE_RECEIVE_ERROR", new FileReceiveErrorHandler());
        messageConsumers.put("FILE_TRANSFER_INFO", new FileTransferInfoHandler(this));
    }

    public String parseErrorCode(int code) {
        return switch (code) {
            case 5000 -> "ERROR: User with this name already exists";
            case 5001 -> "ERROR: Username has an invalid format or length";
            case 5002 -> "ERROR: Already logged in";
            case 6000 -> "ERROR: User is not logged in";
            case 7000 -> "ERROR: No pong received";
            case 8000 -> "ERROR: Pong without ping";
            case 4000 -> "ERROR: No user with such username";
            default -> null;
        };
    }

    public void printMenu() {
        System.out.println("\n----- Chat Application -----\n");
        System.out.println("--- USER GUIDE ---");
        System.out.println("- Send message to all: @all <your_message>");
        System.out.println("- See all users: /list");
        System.out.println("- Send direct message: direct@ <recipient_username> <your_message>");
        System.out.println("""
                - Play Rock/Paper/Scissors with another user: /game <username>
                \tTo make a move:\s
                \t\t/rps r (for rock)\s
                \t\t/rps p (for paper)\s
                \t\t/rps s (for scissors)""");
        System.out.println("- Send a file: /file <receiver_username> <full_file_path>");
        System.out.println("- See user guide: /help");
        System.out.println("- Log out: /bye\n");
    }

    public String getUsername() {
        return username;
    }

    public void setTransferRequest(TransferRequest transferRequest) {
        this.transferRequest = transferRequest;
    }

    public String getChecksum(String filePath) {
        try {
            return ChecksumUtil.calculateChecksum(filePath);
        } catch (IOException | NoSuchAlgorithmException e) {
            System.err.println("Failed to calculate checksum");
        }
        return null;
    }

    public void uploadFile(FileTransferStart mes) {
        FileInputStream fis;
        OutputStream os;
        try {
            fis = new FileInputStream(mes.filepath());
            os = fileTransferSocket.getOutputStream();
            os.write('s');
            os.write(mes.UUID().toString().getBytes());
            os.flush();
            fis.transferTo(os);
        } catch (IOException e) {
            System.err.println("Failed to upload file: " + FileTransferUtil.getFileName(mes.filepath()));
        } finally {
            try {
                fileTransferSocket.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public void downloadFile(FileTransferInfo mes) {
        File outputFile = new File("../", "result" + mes.filename());
        InputStream is;
        FileOutputStream fos;
        OutputStream os;
        try {
            is = fileTransferSocket.getInputStream();
            fos = new FileOutputStream(outputFile);
            os = fileTransferSocket.getOutputStream();
            os.write('r');
            os.write(mes.uuid().toString().getBytes());
            os.flush();
            is.transferTo(fos);
        } catch (IOException e) {
            System.err.println("Failed to download file" + e.getMessage());
        }

        // Verify the file's integrity by recalculating the checksum
        try {
            String checksum = ChecksumUtil.calculateChecksum(outputFile.getPath());
            if (!checksum.equals(mes.checksum())) {
                throw new IllegalStateException("File integrity check failed. Expected checksum: "
                        + mes.checksum() + ", Actual checksum: " + checksum);
            }
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
