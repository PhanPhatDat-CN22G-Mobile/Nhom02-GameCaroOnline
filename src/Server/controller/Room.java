/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package Server.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import Server.game.caro.Caro;
import Server.game.GameLogic;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import Server.RunServer;
import Server.DB.Layers.BUS.GameMatchBUS;
import Server.DB.Layers.DTO.GameMatch;
import Server.game.caro.History;
import Shared.constant.StreamData;

/**
 *
 * @author Phat Dat < dat at 05.phatdat@gmail.com >
 */
public class Room {

    String id;
    Caro gamelogic;
    Client client1 = null, client2 = null;
    ArrayList<Client> clients = new ArrayList<>();
    boolean gameStarted = false;

    public LocalDateTime startedTime;

    public Room(String id) {
        // room id
        this.id = id;

        // create game logic
        gamelogic = new Caro();
    }

    public boolean isGameStarted() {
        return gameStarted;
    }
    // ===== NEW FEATURES: NEW GAME + UNDO (server side) =====

    /**
     * Reset toàn bộ ván (board + timer + trạng thái started)
     * Lưu ý: game sẽ start lại khi có nước MOVE đầu tiên (logic MOVE hiện có).
     */
    public synchronized void resetMatchAndResetTimers() {
        try { gamelogic.cancelTimer(); } catch (Exception ignore) {}

        this.gameStarted = false;
        this.startedTime = null;

        // reset game logic
        this.gamelogic = new Caro();
    }

    /**
     * Undo 1 nước cuối: rebuild lại Caro bằng cách replay history (bỏ nước cuối)
     * Và reset timer về trạng thái chờ start lại khi có MOVE tiếp theo.
     */
    public synchronized boolean undoOneMoveAndResetTimers() {
        if (gamelogic == null) return false;

        ArrayList<History> history = gamelogic.getHistory();
        if (history == null || history.isEmpty()) return false;

        // copy history bỏ phần tử cuối
        ArrayList<History> replay = new ArrayList<>(history);
        replay.remove(replay.size() - 1);

        try { gamelogic.cancelTimer(); } catch (Exception ignore) {}

        // build caro mới
        Caro newCaro = new Caro();
        for (History h : replay) {
            // replay lại các nước đã đi
            newCaro.move(h.getRow(), h.getColumn(), h.getPlayerEmail());
        }

        this.gamelogic = newCaro;

        // reset timer/state: game sẽ start lại khi có MOVE kế tiếp
        this.gameStarted = false;
        this.startedTime = null;

        return true;
    }

    public void startGame() {
        startedTime = LocalDateTime.now();
        gameStarted = true;
        gamelogic.getTurnTimer()
                .setTimerCallBack(
                        // end turn callback
                        (Callable) () -> {
                            // TURN_TIMER_END;<winner-email>
                            broadcast(
                                    StreamData.Type.GAME_EVENT + ";"
                                    + StreamData.Type.TURN_TIMER_END.name() + ";"
                                    + gamelogic.getLastMoveEmail()
                            );
                            return null;
                        },
                        // tick turn callback
                        (Callable) () -> {
                            broadcast(
                                    StreamData.Type.GAME_EVENT + ";"
                                    + StreamData.Type.TURN_TICK.name() + ";"
                                    + gamelogic.getTurnTimer().getCurrentTick()
                            );
                            return null;
                        },
                        // tick interval
                        Caro.TURN_TIME_LIMIT / 10
                );

        gamelogic.getMatchTimer()
                .setTimerCallBack(
                        // end match callback
                        (Callable) () -> {

                            // tinh diem hoa
                            new GameMatchBUS().add(new GameMatch(
                                    client1.getLoginPlayer().getId(),
                                    client1.getLoginPlayer().getId(),
                                    -1,
                                    gamelogic.getMatchTimer().getCurrentTick(),
                                    gamelogic.getHistory().size(),
                                    startedTime
                            ));

                            broadcast(
                                    StreamData.Type.GAME_EVENT + ";"
                                    + StreamData.Type.MATCH_TIMER_END.name()
                            );
                            return null;
                        },
                        // tick match callback
                        (Callable) () -> {
                            broadcast(
                                    StreamData.Type.GAME_EVENT + ";"
                                    + StreamData.Type.MATCH_TICK.name() + ";"
                                    + gamelogic.getMatchTimer().getCurrentTick()
                            );
                            return null;
                        },
                        // tick interval
                        Caro.MATCH_TIME_LIMIT / 10
                );
    }
    // ===== NEW: pending requests =====
    private String pendingNewGameBy = null; // email người yêu cầu ván mới
    private String pendingUndoBy = null;    // email người yêu cầu undo

    public String getPendingNewGameBy() { return pendingNewGameBy; }
    public void setPendingNewGameBy(String email) { this.pendingNewGameBy = email; }
    public void clearPendingNewGame() { this.pendingNewGameBy = null; }

    public String getPendingUndoBy() { return pendingUndoBy; }
    public void setPendingUndoBy(String email) { this.pendingUndoBy = email; }
    public void clearPendingUndo() { this.pendingUndoBy = null; }

    // ===== NEW: reset whole game =====
    public void resetGameState() {
        try { if (gamelogic != null) gamelogic.cancelTimer(); } catch (Exception ignored) {}
        gamelogic = new Caro();
        gameStarted = false;
    }

    // ===== NEW: undo 1 move by rebuilding Caro from history-1 =====
    public boolean undoOneMove() {
        try {
            if (gamelogic == null) return false;
            ArrayList<History> oldHis = gamelogic.getHistory();
            if (oldHis == null || oldHis.isEmpty()) return false;

            // copy history except last
            ArrayList<History> remain = new ArrayList<>(oldHis);
            remain.remove(remain.size() - 1);

            try { gamelogic.cancelTimer(); } catch (Exception ignored) {}

            Caro newGame = new Caro();
            for (History h : remain) {
                // re-apply moves to rebuild board
                newGame.move(h.getRow(), h.getColumn(), h.getPlayerEmail());
            }

            gamelogic = newGame;
            gameStarted = !remain.isEmpty();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // add/remove client
    public boolean addClient(Client c, boolean isWatcher) {
        if (!clients.contains(c)) {
            clients.add(c);

            if (!isWatcher) {
                if (client1 == null) {
                    client1 = c;
                } else if (client2 == null) {
                    client2 = c;
                }
            }

            return true;
        }
        return false;
    }

    public boolean removeClient(Client c) {
        if (clients.contains(c)) {
            clients.remove(c);
            return true;
        }
        return false;
    }

    // broadcast messages
    public void broadcast(String msg) {
        clients.forEach((c) -> {
            c.sendData(msg);
        });
    }

    public void close(String reason) {
        // notify all client in room
        broadcast(StreamData.Type.CLOSE_ROOM.name() + ";" + reason);

        // remove reference
        clients.forEach((client) -> {
            client.setJoinedRoom(null);
        });

        // remove all clients
        clients.clear();

        // remove room
        RunServer.roomManager.remove(this);
    }

    // get room data
    public String getFullData() {
        String data = "";

        // player data
        data += getClient12InGameData() + ";";
        data += getListClientData() + ";";
        // timer
        data += getTimerData() + ";";
        // board
        data += getBoardData();

        return data;
    }

    public String getTimerData() {
        String data = "";

        data += Caro.MATCH_TIME_LIMIT + ";" + gamelogic.getMatchTimer().getCurrentTick() + ";";
        data += Caro.TURN_TIME_LIMIT + ";" + gamelogic.getTurnTimer().getCurrentTick();

        return data;
    }

    public String getBoardData() {
        ArrayList<History> history = gamelogic.getHistory();

        String data = history.size() + ";";
        for (History his : history) {
            data += his.getRow() + ";" + his.getColumn() + ";" + his.getPlayerEmail() + ";";
        }

        return data.substring(0, data.length() - 1); // bỏ dấu ; ở cuối
    }

    public String getClient12InGameData() {
        String data = "";

        data += (client1 == null ? Client.getEmptyInGameData() : client1.getInGameData() + ";");
        data += (client2 == null ? Client.getEmptyInGameData() : client2.getInGameData());

        return data;
    }

    public String getListClientData() {
        // kết quả trả về có dạng playerCount;player1_data;player2_data;...;playerN_data

        String data = clients.size() + ";";

        for (Client c : clients) {
            data += c.getInGameData() + ";";
        }

        return data.substring(0, data.length() - 1); // bỏ dấu ; ở cuối
    }

    // gets sets
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public GameLogic getGamelogic() {
        return gamelogic;
    }

    public void setGamelogic(Caro gamelogic) {
        this.gamelogic = gamelogic;
    }

    public Client getClient1() {
        return client1;
    }

    public void setClient1(Client client1) {
        this.client1 = client1;
    }

    public Client getClient2() {
        return client2;
    }

    public void setClient2(Client client2) {
        this.client2 = client2;
    }

    public ArrayList<Client> getClients() {
        return clients;
    }

    public void setClients(ArrayList<Client> clients) {
        this.clients = clients;
    }

}
