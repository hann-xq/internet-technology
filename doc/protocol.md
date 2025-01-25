# Protocol description

This client-server protocol describes the following scenarios:

- Setting up a connection between client and server.
- Broadcasting a message to all connected clients.
- Periodically sending heartbeat to connected clients.
- Disconnection from the server.
- Handling invalid messages.

In the description below, `C -> S` represents a message from the client `C` is send to server `S`. When applicable, `C`
is extended with a number to indicate a specific client, e.g., `C1`, `C2`, etc. The keyword `others` is used to indicate
all other clients except for the client who made the request. Messages can contain a JSON body. Text shown between `<`
and `>` are placeholders.

The protocol follows the formal JSON specification, RFC 8259, available on https://www.rfc-editor.org/rfc/rfc8259.html

# 1. Establishing a connection

The client first sets up a socket connection to which the server responds with a welcome message. The client supplies a
username on which the server responds with an OK if the username is accepted or an ERROR with a number in case of an
error.
_Note:_ A username may only consist of characters, numbers, and underscores ('_') and has a length between 3 and 14
characters.

## 1.1 Happy flow

Client sets up the connection with server.

```
S -> C: READY {"version": "<server version number>"}
```

- `<server version number>`: the semantic version number of the server.

After a while when the client logs the user in:

```
C -> S: ENTER {"username":"<username>"}
S -> C: ENTER_RESP {"status":"OK"}
```

- `<username>`: the username of the user that needs to be logged in.
  To other clients (Only applicable when working on Level 2):

```
S -> others: JOINED {"username":"<username>"}
```

## 1.2 Unhappy flow

```
S -> C: ENTER_RESP {"status":"ERROR", "code":<error code>}
```      

Possible `<error code>`:

| Error code | Description                              |
|------------|------------------------------------------|
| 5000       | User with this name already exists       |
| 5001       | Username has an invalid format or length |      
| 5002       | Already logged in                        |

# 2. Broadcast message

Sends a message from a client to all other clients. The sending client does not receive the message itself but gets a
confirmation that the message has been sent.

## 2.1 Happy flow

```
C -> S: BROADCAST_REQ {"message":"<message>"}
S -> C: BROADCAST_RESP {"status":"OK"}
```

- `<message>`: the message that must be sent.

Other clients receive the message as follows:

```
S -> others: BROADCAST {"username":"<username>","message":"<message>"}   
```   

- `<username>`: the username of the user that is sending the message.

## 2.2 Unhappy flow

```
S -> C: BROADCAST_RESP {"status": "ERROR", "code": <error code>}
```

Possible `<error code>`:

| Error code | Description           |
|------------|-----------------------|
| 6000       | User is not logged in |

# 3. Heartbeat message

Sends a ping message to the client to check whether the client is still active. The receiving client should respond with
a pong message to confirm it is still active. If after 3 seconds no pong message has been received by the server, the
connection to the client is closed. Before closing, the client is notified with a HANGUP message, with reason code 7000.

The server sends a ping message to a client every 10 seconds. The first ping message is send to the client 10 seconds
after the client is logged in.

When the server receives a PONG message while it is not expecting one, a PONG_ERROR message will be returned.

## 3.1 Happy flow

```
S -> C: PING
C -> S: PONG
```     

## 3.2 Unhappy flow

```
S -> C: HANGUP {"reason": <reason code>}
[Server disconnects the client]
```      

Possible `<reason code>`:

| Reason code | Description      |
|-------------|------------------|
| 7000        | No pong received |    

```
S -> C: PONG_ERROR {"code": <error code>}
```

Possible `<error code>`:

| Error code | Description       |
|------------|-------------------|
| 8000       | Pong without ping |    

# 4. Termination of the connection

When the connection needs to be terminated, the client sends a bye message. This will be answered (with a BYE_RESP
message) after which the server will close the socket connection.

## 4.1 Happy flow

```
C -> S: BYE
S -> C: BYE_RESP {"status":"OK"}
[Server closes the socket connection]
```

Other, still connected clients, clients receive:

```
S -> others: LEFT {"username":"<username>"}
```

## 4.2 Unhappy flow

- None

# 5. Invalid message header

If the client sends an invalid message header (not defined above), the server replies with an unknown command message.
The client remains connected.

Example:

```
C -> S: MSG This is an invalid message
S -> C: UNKNOWN_COMMAND
```

# 6. Invalid message body

If the client sends a valid message, but the body is not valid JSON, the server replies with a pars error message. The
client remains connected.

Example:

```
C -> S: BROADCAST_REQ {"aaaa}
S -> C: PARSE_ERROR
```

# 7. List all connected users

Shows the client a list of all connected users on the server.

## Happy flow

```
C -> S: LIST_REQ
S -> C: LIST {"users":[<list>]}
(Server sends a list of connected users)
```

`<list>` : the list of all connected users in the server

## Unhappy flow

```
S -> C: LIST_RESP {"status":"ERROR","code":<code>}
```

Possible `<error code>`:

| Error code | Description        |
|------------|--------------------|
| 6000       | User not logged in |

# 8. Send private messages

Sends a messages from one client to one other client. The sender does not receive the message itself but gets a
confirmation that the message has been sent.

## Happy flow

```
C -> S: DIRECT_REQ {"username":"<username>","message":"<message>"}
S -> C: DIRECT_RESP {"status":"OK"}
```

- `<username`: username of the receiver of the message
- `<message>`: the message that must be sent.

Receiving client receives the message as follows:

```
S -> other C: DIRECT {"username":"<username>","message":"<message>"}   
```   

- `<username>`: the username of the user that is sending the message.
- `<message>`: the message that was sent.

## Unhappy flow

```
S -> C: DIRECT_RESP {"status":"ERROR","code":<error code>}
```

Possible `<error code>`:

| Error code | Description                |
|------------|----------------------------|
| 4000       | No user with such username |
| 6000       | User not logged in         |

# 9. Rock/paper/scissors game

## Starting the game

### Happy flow

The user requests to start the game.

```
C1 -> S: START_GAME_REQ {"username":"<username>"}
S -> C1: START_GAME_RESP {"status":"OK"}
```

- `<username>`: the username of the opposing player.

If the status is OK, the game immediately starts.
On the other player's end, they receive a message that a game is started.

```
S -> C2: GAME_STARTED {"username":"<username>"}
```

- `<username>`: the username of the opposing player.

### Unhappy flow

If a user wants to start playing while there is already a game happening, they receive an error message.
If a user wants to start playing while they are already in the game, they will receive an error message.
If the user wants to invite a player using an unknown username, they will receive an error message.

```
C -> S: START_GAME_REQ {"username":"<username>"}
S -> C: START_GAME_RESP {"status":"ERROR","code":<code>}
```

In the case of error code 2000, the response message will be different

```
C -> S: START_GAME_REQ {"username":"<username>"}
S -> C: START_GAME_RESP {"status":"ERROR","code":<code>, "player1":<username>,"player2":<username>}
```

- `<username>`: the username of the players in the current game.

Possible `<error code>`:

| Error code | Description                   |
|------------|-------------------------------|
| 2000       | A game is already in progress |
| 2001       | User is already in game       |
| 4000       | No user with such username    |
| 6000       | Not logged in                 |

If one player disconnects during the game, the game is ended. The other player will get an error message

```
S -> C: GAME_ERROR {"status":"ERROR","code":<code>}
```

Possible `<error code>`:

| Error code | Description                  |
|------------|------------------------------|
| 2005       | Other player is disconnected |

## Playing the game

### Happy flow

After the game starts, each player has 15 seconds to send their move of the round.

```
C -> S: GAME_PLAY_REQ {"move":"<move>"} 
S -> C: GAME_PLAY_RESP {"status":"OK"}
```

- `<play>`: the move that the user picks (rock/paper/scissor).

Possible plays:

| Play     | Message                    |
|----------|----------------------------|
| ROCK     | GAME_PLAY_REQ {"move":"r"} |
| PAPER    | GAME_PLAY_REQ {"move":"p"} |
| SCISSORS | GAME_PLAY_REQ {"move":"s"} |

### Unhappy flow

If after 15 seconds, and the user/the opponent has not dealt their move yet, the server will send an error message to
both players.

```
C -> S: GAME_PLAY_REQ {"move":"<move>"} 
S -> C: GAME_PLAY_RESP {"status":"ERROR","code":<code>}
```

- `<play>`: the move that the user picks (rock/paper/scissor).

Possible `<error code>`:

| Error code | Description       |
|------------|-------------------|
| 2002       | Cannot play twice | 
| 2003       | Invalid move      | 
| 2004       | Not in game       | 
| 6000       | Not logged in     | 

## Results of the game

### Happy flow

After the server receives moves from both players, it sends the results back to **both** players

```
S -> C: RESULT {"winner":"<username>","opponentPlay":"<play>"}
```

- `<username>`: username of the user that won the game. If it is a tie, then it is `null`.
- `<play>`: what the opposing player draws in the game

### Unhappy flow

None

# 10. File transfer

## 10.1 Request to send file

The sending client initiates a file transfer request to the server.

### Happy flow

*C1 and C2 will be called sender C and receiver C to be more clear

```
sender C -> S: FILE_SEND_REQ {"receiver":<username>,"filename":<filename>,"filesize":<filesize>,"checksum":<checksum>}
S -> sender C: FILE_SEND_RESP {"status":"OK"}
```

- `<username>`: Username of the receiving client.
- `<filename>`: Name of the file being transferred.
- `<checksum>`: checksum of the file for integrity verification.
- `<filesize>`: Size of the file in bytes.

```
S -> receiver C: FILE_RECEIVE_REQ {"sender":<username>,"filename":<filename>,"filesize":<filesize>,"checksum":<checksum>}
```

- `<username>`: Username of the sender.
- `<filename>`: Name of the file being transferred.
- `<checksum>`: checksum of the file for integrity verification.
- `<filesize>`: Size of the file in bytes.

### Unhappy flow

```
S -> sender C: FILE_SEND_RESP {"status":"ERROR","code":<error code>}
```

Possible `<error code>`:

| Error code | Description                |
|------------|----------------------------|
| 4000       | No user with such username |
| 6000       | User not logged in         |

## 10.2 Permission to receive file

The receiving client accepts or denies to receive the file.

### Happy Flow

```
receiver C -> S: FILE_RECEIVE_RESP {"status":"ACCEPTED","sender":<sender username>}
S -> sender C: FILE_TRANSFER_START {"receiver":<username>}
```

If the request is denied:

```
receiver C -> S: FILE_RECEIVE_RESP {"status":"DENIED","sender":<sender username>}
S -> sender C: FILE_TRANSFER_ABORT {"receiver":<username>}
```

## 10.3 Upload file

The sender client uploads the file to the server over the separate socket.

- Sender opens a new socket connection to port 1338.
- Sender transmits the file data over the socket.
- Server calculates the checksum of the received file and verifies it against the checksum sent before.
- After these steps, the server responds with a status:

### Happy flow

```
S -> sender C: FILE_UPLOAD_RESP {"status":"OK"}
```

### Unhappy flow

```
S -> sender C: FILE_UPLOAD_RESP {"status":"ERROR","code":<error code>}
```

Possible `<error code>`:

| Error code | Description                    |
|------------|--------------------------------|
| 1000       | Checksum mismatch              |
| 1001       | Connection error during upload |

## 10.4 Download file to receiver client

The receiving client connects to the server to download the file.

- Receiver opens a new socket connection to port 1338.
- Server streams the file to the receiver.
- Receiver calculates the checksum of the received file and verifies it against the original checksum.
- Server responds with a status:

### Happy flow

```
S -> receiver C: FILE_DOWNLOAD_RESP {"status":"OK"}
```

### Unhappy flow

```
S -> receiver C: FILE_DOWNLOAD_RESP {"status":"ERROR","code":<error code>}
```

Possible `<error code>`:

| Error code | Description                      |
|------------|----------------------------------|
| 1000       | Checksum mismatch                |
| 1001       | Connection error during download |
