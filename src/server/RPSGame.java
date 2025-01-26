package server;

import com.fasterxml.jackson.core.JsonProcessingException;
import messages.rpsGame.GamePlayResp;

public class RPSGame {
    private String player1;
    private String player2;
    private String move1;
    private String move2;

    public RPSGame(String player1, String player2) {
        this.player1 = player1;
        this.player2 = player2;
    }

    public boolean isInGame(String username) {
        return username.equals(player1) || username.equals(player2);
    }

    public boolean isValidMove(String move) {
        return move.equals("r") || move.equals("p") || move.equals("s");
    }

    public boolean hasPlayed(String username) {
        if (username.equals(player1)) {
            return move1 != null;
        }
        if (username.equals(player2)) {
            return move2 != null;
        }
        return false;
    }

    public void playGame(ServerClient client, String move) {
        try {
            if (!isInGame(client.getUsername())) {
                client.sendMessage("GAME_PLAY_RESP", new GamePlayResp("ERROR", 2004));
                return;
            }
            if (hasPlayed(client.getUsername())) {
                client.sendMessage("GAME_PLAY_RESP", new GamePlayResp("ERROR", 2002));
                return;
            }
            if (!isValidMove(move)) {
                client.sendMessage("GAME_PLAY_RESP", new GamePlayResp("ERROR", 2003));
                return;
            }

            client.sendMessage("GAME_PLAY_RESP", new GamePlayResp("OK", null));
            if (client.getUsername().equals(player1)) {
                setMove1(move);
            } else {
                setMove2(move);
            }

        } catch (JsonProcessingException e) {
            System.err.println("Error sending game play response");
        }

    }

    private void setMove1(String move1) {
        this.move1 = move1;
    }

    private void setMove2(String move2) {
        this.move2 = move2;
    }

    public String getMove1() {
        return move1;
    }

    public String getMove2() {
        return move2;
    }

    public String getPlayer1() {
        return player1;
    }

    public String getPlayer2() {
        return player2;
    }

    public boolean bothMovesSet() {
        return move1 != null && move2 != null;
    }

    public String getWinner() {
        if (move1.equals(move2)) {
            return null;
        }

        if ((move1.equals("r") && move2.equals("s")) ||
                (move1.equals("s") && move2.equals("p")) ||
                (move1.equals("p") && move2.equals("r"))) {
            return player1;
        }

        return player2;
    }
}
