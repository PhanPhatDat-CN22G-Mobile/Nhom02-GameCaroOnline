/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package Server.controller;

import Server.DB.Layers.BUS.GameMatchBUS;
import Server.DB.Layers.BUS.PlayerBUS;
import Server.DB.Layers.DTO.GameMatch;
import Server.DB.Layers.DTO.Player;
import Server.RunServer;
import Server.game.caro.Caro;
import Shared.constant.Code;
import Shared.constant.StreamData;
import Shared.helper.CustumDateTimeFormatter;
import Shared.helper.Line;
import Shared.security.AES;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author Phat Dat < dat at 05.phatdat@gmail.com >
 */
public class Client implements Runnable {

    Socket s;
    DataInputStream dis;
    DataOutputStream dos;

    Player loginPlayer;
    Client cCompetitor;
    Room joinedRoom; // if == null => chua vao phong nao het
    AES aes;

    boolean findingMatch = false;
    String acceptPairMatchStatus = "_"; // yes/no/_

    // ======= cleanup chỉ chạy 1 lần =======
    private volatile boolean cleanedUp = false;
    private volatile boolean running = true;

    public Client(Socket s) throws IOException {
        this.s = s;
        this.dis = new DataInputStream(s.getInputStream());
        this.dos = new DataOutputStream(s.getOutputStream());
    }

    @Override
    public void run() {
        String received;

        while (!RunServer.isShutDown && running) {
            try {
                received = dis.readUTF();

                // decrypt data if needed
                if (aes != null) {
                    received = aes.decrypt(received);
                }

                StreamData.Type type = StreamData.getTypeFromData(received);

                switch (type) {
                    case AESKEY:
                        onReceiveAESKey(received);
                        break;

                    case LOGIN:
                        onReceiveLogin(received);
                        break;

                    case SIGNUP:
                        onReceiveSignup(received);
                        break;

                    case LOGOUT:
                        onReceiveLogout(received);
                        break;

                    case LIST_ROOM:
                        onReceiveListRoom(received);
                        break;

                    case LIST_ONLINE:
                        onReceiveListOnline(received);
                        break;

                    case CREATE_ROOM:
                        onReceiveCreateRoom(received);
                        break;

                    case JOIN_ROOM:
                        onReceiveJoinRoom(received);
                        break;

                    case WATCH_ROOM:
                        onReceiveWatchRoom(received);
                        break;

                    case FIND_MATCH:
                        onReceiveFindMatch(received);
                        break;

                    case CANCEL_FIND_MATCH:
                        onReceiveCancelFindMatch(received);
                        break;

                    case REQUEST_PAIR_MATCH:
                        onReceiveRequestPairMatch(received);
                        break;

                    case RESULT_PAIR_MATCH:
                        // server->client only
                        break;

                    case DATA_ROOM:
                        onReceiveDataRoom(received);
                        break;

                    case CHAT_ROOM:
                        onReceiveChatRoom(received);
                        break;

                    case LEAVE_ROOM:
                        onReceiveLeaveRoom(received);
                        break;

                    case GET_PROFILE:
                        onReceiveGetProfile(received);
                        break;

                    case EDIT_PROFILE:
                        onReceiveEditProfile(received);
                        break;

                    case CHANGE_PASSWORD:
                        onReceiveChangePassword(received);
                        break;

                    case GAME_EVENT:
                        onReceiveGameEvent(received);
                        break;

                    case EXIT:
                        // client chủ động gửi EXIT
                        running = false;
                        break;

                    default:
                        break;
                }

            } catch (IOException ex) {
                // client tắt ngang / mất kết nối
                cleanupOnDisconnect();
                break;
            } catch (Exception ex) {
                // không để chết thread vì runtime error
                Logger.getLogger(Client.class.getName()).log(Level.SEVERE, "Client thread error", ex);
            }
        }

        cleanupOnDisconnect();
    }

    // ============================ SAFE HELPERS ============================
    private String safeEmail() {
        try {
            return (loginPlayer != null && loginPlayer.getEmail() != null) ? loginPlayer.getEmail() : "UNKNOWN_EMAIL";
        } catch (Exception e) {
            return "UNKNOWN_EMAIL";
        }
    }

    private String safeNameId() {
        try {
            return (loginPlayer != null) ? loginPlayer.getNameId() : "UNKNOWN_PLAYER";
        } catch (Exception e) {
            return "UNKNOWN_PLAYER";
        }
    }

    private boolean isSocketAlive() {
        return s != null && !s.isClosed() && s.isConnected();
    }

    /**
     * Cleanup khi client disconnect: rời phòng (không gửi lại cho client),
     * gỡ findingMatch, gỡ competitor, close socket/stream, remove khỏi manager.
     * Chạy 1 lần duy nhất.
     */
    private void cleanupOnDisconnect() {
        if (cleanedUp) return;
        cleanedUp = true;

        findingMatch = false;

        // thả competitor để tránh treo pair
        try {
            if (cCompetitor != null) {
                try {
                    if (cCompetitor.isSocketAlive()) {
                        cCompetitor.sendData(StreamData.Type.RESULT_PAIR_MATCH.name() + ";failed;" + Code.COMPETITOR_LEAVE);
                    }
                } catch (Exception ignore) {}
                cCompetitor.cCompetitor = null;
            }
        } catch (Exception ignore) {
        } finally {
            cCompetitor = null;
        }

        // rời room/đóng room (KHÔNG sendData về chính mình)
        try {
            leaveRoomSilentlyBecauseDisconnected();
        } catch (Exception ignore) {}

        // close tài nguyên
        try { if (s != null) s.close(); } catch (Exception ignore) {}
        try { if (dis != null) dis.close(); } catch (Exception ignore) {}
        try { if (dos != null) dos.close(); } catch (Exception ignore) {}

        // remove khỏi clientManager
        try {
            if (RunServer.clientManager != null) {
                RunServer.clientManager.remove(this);
            }
        } catch (Exception ignore) {}
    }

    /**
     * Khi client disconnect: nếu đang ở room
     * - nếu là player -> close room
     * - nếu watcher -> broadcast "đã thoát" rồi remove khỏi room
     * Tuyệt đối KHÔNG sendData về client này.
     */
    private void leaveRoomSilentlyBecauseDisconnected() {
        if (joinedRoom == null) return;

        Room room = joinedRoom;

        Client p1 = null;
        Client p2 = null;
        try { p1 = room.getClient1(); } catch (Exception ignore) {}
        try { p2 = room.getClient2(); } catch (Exception ignore) {}

        boolean isPlayer = (p1 == this) || (p2 == this);

        if (isPlayer) {
            room.close("Người chơi " + safeNameId() + " đã thoát phòng.");
            joinedRoom = null;
            return;
        }

        try {
            String data = CustumDateTimeFormatter.getCurrentTimeFormatted() + ";SERVER;" + safeNameId() + " đã thoát";
            room.broadcast(StreamData.Type.CHAT_ROOM + ";" + data);
        } catch (Exception ignore) {}

        try {
            room.removeClient(this);
        } catch (Exception ignore) {
        } finally {
            joinedRoom = null;
        }
    }
    // =====================================================================

    // listen events
    private void onReceiveAESKey(String received) {
        String keyEncrypted = received.split(";")[1];
        String aesKey = RunServer.serverSide.decrypt(keyEncrypted);
        setAes(new AES(aesKey));
        sendData(StreamData.Type.AESKEY.name());
    }

    private void onReceiveLogin(String received) {
        String[] splitted = received.split(";");
        String email = splitted[1];
        String password = splitted[2];

        if (RunServer.clientManager.find(email) != null) {
            sendData(StreamData.Type.LOGIN.name() + ";failed;" + Code.ACCOUNT_LOGEDIN);
            return;
        }

        String result = new PlayerBUS().checkLogin(email, password);

        if (result.split(";")[0].equals("success")) {
            this.loginPlayer = new PlayerBUS().getByEmail(email); // có avatar/profile đầy đủ
        }

        sendData(StreamData.Type.LOGIN.name() + ";" + result);
    }

    private void onReceiveSignup(String received) {
        String[] splitted = received.split(";");
        String email = splitted[1];
        String password = splitted[2];
        String avatar = splitted[3];
        String name = splitted[4];
        String gender = splitted[5];
        int yearOfBirth = Integer.parseInt(splitted[6]);

        String result = new PlayerBUS().signup(email, password, avatar, name, gender, yearOfBirth);
        sendData(StreamData.Type.SIGNUP.name() + ";" + result);
    }

    private void onReceiveLogout(String received) {
        this.loginPlayer = null;
        this.findingMatch = false;
        sendData(StreamData.Type.LOGOUT.name() + ";success");
    }

    private void onReceiveListRoom(String received) {
        String result = "success;";
        ArrayList<Room> listRoom = RunServer.roomManager.getRooms();
        int roomCount = listRoom.size();

        result += roomCount + ";";

        for (Room r : listRoom) {
            String p1 = "_";
            String p2 = "_";
            try {
                if (r.getClient1() != null && r.getClient1().getLoginPlayer() != null) p1 = r.getClient1().getLoginPlayer().getNameId();
            } catch (Exception ignore) {}
            try {
                if (r.getClient2() != null && r.getClient2().getLoginPlayer() != null) p2 = r.getClient2().getLoginPlayer().getNameId();
            } catch (Exception ignore) {}

            String pairData = p1 + " VS " + p2;

            result += r.getId() + ";"
                    + pairData + ";"
                    + r.clients.size() + ";";
        }

        sendData(StreamData.Type.LIST_ROOM.name() + ";" + result);
    }

    private void onReceiveListOnline(String received) {}
    private void onReceiveCreateRoom(String received) {}
    private void onReceiveJoinRoom(String received) {}

    private void onReceiveWatchRoom(String received) {
        String[] splitted = received.split(";");
        String roomId = splitted[1];

        String status = joinRoom(roomId, true);
        sendData(StreamData.Type.WATCH_ROOM.name() + ";" + status);
    }

    // pair match
    private void onReceiveFindMatch(String received) {
        if (this.joinedRoom != null) {
            sendData(StreamData.Type.FIND_MATCH.name() + ";failed;" + Code.ALREADY_INROOM + " #" + this.joinedRoom.getId());
            return;
        }

        Client competitor = RunServer.clientManager.findClientFindingMatch();

        if (competitor == null) {
            this.findingMatch = true;
            sendData(StreamData.Type.FIND_MATCH.name() + ";success");
        } else {
            competitor.findingMatch = false;
            this.findingMatch = false;

            this.cCompetitor = competitor;
            competitor.cCompetitor = this;

            this.sendData(StreamData.Type.REQUEST_PAIR_MATCH.name() + ";" + competitor.safeNameId());
            competitor.sendData(StreamData.Type.REQUEST_PAIR_MATCH.name() + ";" + this.safeNameId());
        }
    }

    private void onReceiveCancelFindMatch(String received) {
        this.findingMatch = false;
        sendData(StreamData.Type.CANCEL_FIND_MATCH.name() + ";success");
    }

    private void onReceiveRequestPairMatch(String received) {
        String[] splitted = received.split(";");
        String requestResult = splitted[1];

        this.acceptPairMatchStatus = requestResult;

        if (cCompetitor == null) {
            sendData(StreamData.Type.RESULT_PAIR_MATCH.name() + ";failed;" + Code.COMPETITOR_LEAVE);
            return;
        }

        if (requestResult.equals("no")) {
            if (this.loginPlayer != null) {
                this.loginPlayer.setScore(this.loginPlayer.getScore() - 1);
                new PlayerBUS().update(this.loginPlayer);
            }

            this.sendData(StreamData.Type.RESULT_PAIR_MATCH.name() + ";failed;" + Code.YOU_CHOOSE_NO);
            cCompetitor.sendData(StreamData.Type.RESULT_PAIR_MATCH.name() + ";failed;" + Code.COMPETITOR_CHOOSE_NO);

            this.acceptPairMatchStatus = "_";
            cCompetitor.acceptPairMatchStatus = "_";
        }

        if (requestResult.equals("yes") && "yes".equals(cCompetitor.acceptPairMatchStatus)) {
            this.sendData(StreamData.Type.RESULT_PAIR_MATCH.name() + ";success");
            cCompetitor.sendData(StreamData.Type.RESULT_PAIR_MATCH.name() + ";success");

            Room newRoom = RunServer.roomManager.createRoom();

            String thisStatus = this.joinRoom(newRoom, false);
            String competitorStatus = cCompetitor.joinRoom(newRoom, false);

            sendData(StreamData.Type.JOIN_ROOM.name() + ";" + thisStatus);
            cCompetitor.sendData(StreamData.Type.JOIN_ROOM.name() + ";" + competitorStatus);

            this.acceptPairMatchStatus = "_";
            cCompetitor.acceptPairMatchStatus = "_";
        }
    }

    // in game
    private void onReceiveDataRoom(String received) {
        String[] splitted = received.split(";");
        String roomId = splitted[1];

        Room room = RunServer.roomManager.find(roomId);
        if (room == null) {
            sendData(StreamData.Type.DATA_ROOM.name() + ";failed;" + Code.ROOM_NOTFOUND + " #" + roomId);
            return;
        }

        // IMPORTANT: dữ liệu player lấy từ loginPlayer (profile thật)
        String data = room.getFullData();
        sendData(StreamData.Type.DATA_ROOM.name() + ";success;" + data);
    }

    private void onReceiveChatRoom(String received) {
        String[] splitted = received.split(";");
        String chatMsg = splitted[1];

        if (joinedRoom != null) {
            String data = CustumDateTimeFormatter.getCurrentTimeFormatted() + ";"
                    + safeNameId() + ";"
                    + chatMsg;

            joinedRoom.broadcast(StreamData.Type.CHAT_ROOM.name() + ";" + data);
        }
    }

    private void onReceiveLeaveRoom(String received) {
        if (joinedRoom == null) return;

        Client p1 = null, p2 = null;
        try { p1 = joinedRoom.getClient1(); } catch (Exception ignore) {}
        try { p2 = joinedRoom.getClient2(); } catch (Exception ignore) {}

        if (p1 == this || p2 == this) {
            joinedRoom.close("Người chơi " + safeNameId() + " đã thoát phòng.");
            joinedRoom = null;
            return;
        }

        String data = CustumDateTimeFormatter.getCurrentTimeFormatted() + ";SERVER;" + safeNameId() + " đã thoát";
        joinedRoom.broadcast(StreamData.Type.CHAT_ROOM + ";" + data);

        joinedRoom.removeClient(this);
        joinedRoom = null;

        if (isSocketAlive()) {
            sendData(StreamData.Type.LEAVE_ROOM.name() + ";success");
        }
    }

    // profile
    private void onReceiveGetProfile(String received) {
        String result;

        String email = received.split(";")[1];

        Player p = new PlayerBUS().getByEmail(email);
        if (p == null) {
            result = "failed;" + Code.ACCOUNT_NOT_FOUND;
        } else {
            result = "success;"
                    + p.getId() + ";"
                    + p.getEmail() + ";"
                    + p.getName() + ";"
                    + p.getAvatar() + ";"
                    + p.getGender() + ";"
                    + p.getYearOfBirth() + ";"
                    + p.getScore() + ";"
                    + p.getMatchCount() + ";"
                    + p.getWinCount() + ";"
                    + p.calculateTieCount() + ";"
                    + p.getLoseCount() + ";"
                    + p.getCurrentStreak() + ";"
                    + p.calculateWinRate();
        }

        sendData(StreamData.Type.GET_PROFILE.name() + ";" + result);
    }

    private void onReceiveEditProfile(String received) {
        try {
            String[] splitted = received.split(";");
            String newEmail = splitted[1];
            String name = splitted[2];
            String avatar = splitted[3];
            int yearOfBirth = Integer.parseInt(splitted[4]);
            String gender = splitted[5];

            if (loginPlayer == null || loginPlayer.getEmail() == null) {
                sendData(StreamData.Type.EDIT_PROFILE + ";failed;" + Code.ACCOUNT_NOT_FOUND);
                return;
            }

            String result = new PlayerBUS().editProfile(loginPlayer.getEmail(), newEmail, name, avatar, yearOfBirth, gender);

            if ("success".equals(result.split(";")[0])) {
                // refresh lại player => avatar trong game chắc chắn đúng
                loginPlayer = new PlayerBUS().getByEmail(newEmail);
            }

            sendData(StreamData.Type.EDIT_PROFILE + ";" + result);

        } catch (NumberFormatException e) {
            sendData(StreamData.Type.EDIT_PROFILE + ";failed;Năm sinh phải là số nguyên");
        }
    }

    private void onReceiveChangePassword(String received) {
        String[] splitted = received.split(";");
        String oldPassword = splitted[1];
        String newPassword = splitted[2];

        if (loginPlayer == null || loginPlayer.getEmail() == null) {
            sendData(StreamData.Type.CHANGE_PASSWORD.name() + ";failed;" + Code.ACCOUNT_NOT_FOUND);
            return;
        }

        String result = new PlayerBUS().changePassword(loginPlayer.getEmail(), oldPassword, newPassword);
        sendData(StreamData.Type.CHANGE_PASSWORD.name() + ";" + result);
    }

    // game event
    private void onReceiveGameEvent(String received) {
        if (joinedRoom == null || joinedRoom.getGamelogic() == null) return;
        if (loginPlayer == null || loginPlayer.getEmail() == null) return;

        String[] splitted = received.split(";");
        StreamData.Type gameEventType = StreamData.getType(splitted[1]);

        Caro caroGame = (Caro) joinedRoom.getGamelogic();

        switch (gameEventType) {

            case MOVE: {
                if (!joinedRoom.isGameStarted()) {
                    joinedRoom.startGame();
                    joinedRoom.broadcast(
                            StreamData.Type.GAME_EVENT + ";"
                                    + StreamData.Type.START + ";"
                                    + Caro.TURN_TIME_LIMIT + ";"
                                    + Caro.MATCH_TIME_LIMIT
                    );
                }

                int row = Integer.parseInt(splitted[2]);
                int column = Integer.parseInt(splitted[3]);

                if (caroGame.move(row, column, loginPlayer.getEmail())) {
                    joinedRoom.gamelogic.restartTurnTimer();

                    joinedRoom.broadcast(
                            StreamData.Type.GAME_EVENT + ";"
                                    + StreamData.Type.MOVE + ";"
                                    + row + ";"
                                    + column + ";"
                                    + loginPlayer.getEmail()
                    );

                    Line winPath = caroGame.CheckWin(row, column);
                    if (winPath != null) {
                        // ... GIỮ NGUYÊN đoạn xử lý WIN của bạn ...
                        caroGame.cancelTimer();

                        joinedRoom.broadcast(
                                StreamData.Type.GAME_EVENT + ";"
                                        + StreamData.Type.WIN + ";"
                                        + loginPlayer.getEmail()
                        );
                    }
                }
                break;
            }

            // ===================== NEW GAME FLOW =====================
            case NEW_GAME: {
                // chỉ người chơi (không phải watcher) mới được yêu cầu
                if (cCompetitor == null || cCompetitor.loginPlayer == null) break;

                // lưu pending ai là người xin
                joinedRoom.setPendingNewGameBy(loginPlayer.getEmail());

                // gửi request sang đối thủ (để nó hiện popup Accept/Decline)
                cCompetitor.sendData(
                        StreamData.Type.GAME_EVENT + ";"
                                + StreamData.Type.NEW_GAME + ";"
                                + loginPlayer.getEmail()
                );

                // (tuỳ chọn) báo cho viewer biết
                joinedRoom.broadcast(StreamData.Type.CHAT_ROOM + ";"
                        + CustumDateTimeFormatter.getCurrentTimeFormatted()
                        + ";SERVER;"
                        + safeNameId() + " yêu cầu tạo ván mới."
                );
                break;
            }

            case NEW_GAME_ACCEPT: {
                // format client gửi: GAME_EVENT;NEW_GAME_ACCEPT;yes/no
                if (cCompetitor == null || joinedRoom.getPendingNewGameBy() == null) break;

                String decision = (splitted.length >= 3) ? splitted[2] : "no";
                String requesterEmail = joinedRoom.getPendingNewGameBy();

                // nếu không đồng ý -> báo lại cho requester
                if (!"yes".equalsIgnoreCase(decision)) {
                    // tìm requester client: hoặc mình (nếu mình là requester) hoặc competitor
                    Client requesterClient = null;
                    if (loginPlayer != null && loginPlayer.getEmail() != null && loginPlayer.getEmail().equals(requesterEmail)) {
                        requesterClient = this;
                    } else if (cCompetitor != null && cCompetitor.loginPlayer != null
                            && requesterEmail.equals(cCompetitor.loginPlayer.getEmail())) {
                        requesterClient = cCompetitor;
                    }

                    if (requesterClient != null) {
                        requesterClient.sendData(
                                StreamData.Type.GAME_EVENT + ";"
                                        + StreamData.Type.NEW_GAME_ACCEPT + ";no;"
                                        + (loginPlayer != null ? loginPlayer.getEmail() : "UNKNOWN")
                        );
                    }

                    joinedRoom.clearPendingNewGame();
                    break;
                }

                // đồng ý -> reset game trên server
                joinedRoom.resetGameState();
                joinedRoom.clearPendingNewGame();

                // broadcast cho cả phòng để 2 bên reload DATA_ROOM
                joinedRoom.broadcast(
                        StreamData.Type.GAME_EVENT + ";"
                                + StreamData.Type.NEW_GAME_ACCEPT + ";yes;"
                                + requesterEmail
                );
                break;
            }

            // ===================== UNDO FLOW =====================
            case UNDO: {
                if (cCompetitor == null || cCompetitor.loginPlayer == null) break;

                joinedRoom.setPendingUndoBy(loginPlayer.getEmail());

                // gửi request sang đối thủ
                cCompetitor.sendData(
                        StreamData.Type.GAME_EVENT + ";"
                                + StreamData.Type.UNDO + ";"
                                + loginPlayer.getEmail()
                );

                joinedRoom.broadcast(StreamData.Type.CHAT_ROOM + ";"
                        + CustumDateTimeFormatter.getCurrentTimeFormatted()
                        + ";SERVER;"
                        + safeNameId() + " yêu cầu đánh lại (undo)."
                );
                break;
            }

            case UNDO_ACCEPT: {
                if (cCompetitor == null || joinedRoom.getPendingUndoBy() == null) break;

                String decision = (splitted.length >= 3) ? splitted[2] : "no";
                String requesterEmail = joinedRoom.getPendingUndoBy();

                if (!"yes".equalsIgnoreCase(decision)) {
                    Client requesterClient = null;
                    if (loginPlayer != null && loginPlayer.getEmail() != null && loginPlayer.getEmail().equals(requesterEmail)) {
                        requesterClient = this;
                    } else if (cCompetitor != null && cCompetitor.loginPlayer != null
                            && requesterEmail.equals(cCompetitor.loginPlayer.getEmail())) {
                        requesterClient = cCompetitor;
                    }

                    if (requesterClient != null) {
                        requesterClient.sendData(
                                StreamData.Type.GAME_EVENT + ";"
                                        + StreamData.Type.UNDO_ACCEPT + ";no;"
                                        + (loginPlayer != null ? loginPlayer.getEmail() : "UNKNOWN")
                        );
                    }

                    joinedRoom.clearPendingUndo();
                    break;
                }

                // đồng ý -> undo 1 nước trên server
                boolean ok = joinedRoom.undoOneMove();
                joinedRoom.clearPendingUndo();

                if (ok) {
                    joinedRoom.broadcast(
                            StreamData.Type.GAME_EVENT + ";"
                                    + StreamData.Type.UNDO_ACCEPT + ";yes;"
                                    + requesterEmail
                    );
                } else {
                    // không undo được -> báo cho requester
                    Client requesterClient = null;
                    if (loginPlayer != null && loginPlayer.getEmail() != null && loginPlayer.getEmail().equals(requesterEmail)) {
                        requesterClient = this;
                    } else if (cCompetitor != null && cCompetitor.loginPlayer != null
                            && requesterEmail.equals(cCompetitor.loginPlayer.getEmail())) {
                        requesterClient = cCompetitor;
                    }
                    if (requesterClient != null) {
                        requesterClient.sendData(
                                StreamData.Type.GAME_EVENT + ";"
                                        + StreamData.Type.UNDO_ACCEPT + ";no;"
                                        + "SERVER_UNDO_FAILED"
                        );
                    }
                }
                break;
            }

            // ===================== SURRENDER giữ nguyên nếu bạn muốn =====================
            case SURRENDER: {
                caroGame.cancelTimer();
                joinedRoom.broadcast(
                        StreamData.Type.GAME_EVENT + ";"
                                + StreamData.Type.SURRENDER + ";"
                                + loginPlayer.getEmail()
                );
                break;
            }

            default:
                break;
        }
    }


    // ============================ send data ===============================
    public String sendData(String data) {
        if (!isSocketAlive()) return "failed;socket_closed";

        try {
            if (aes != null) {
                String encrypted = aes.encrypt(data);
                this.dos.writeUTF(encrypted);
            } else {
                this.dos.writeUTF(data);
            }
            return "success";
        } catch (IOException e) {
            // FIX NPE: không dùng loginPlayer.getEmail() trực tiếp
            System.err.println("Send data failed to " + safeEmail() + " | " + e.getMessage());
            cleanupOnDisconnect();
            return "failed;" + e.getMessage();
        } catch (Exception e) {
            System.err.println("Send data failed to " + safeEmail() + " | " + e.getMessage());
            cleanupOnDisconnect();
            return "failed;" + e.getMessage();
        }
    }

    public String sendPureData(String data) {
        if (!isSocketAlive()) return "failed;socket_closed";

        try {
            this.dos.writeUTF(data);
            return "success";
        } catch (IOException e) {
            System.err.println("Send pure data failed to " + safeEmail() + " | " + e.getMessage());
            cleanupOnDisconnect();
            return "failed;" + e.getMessage();
        } catch (Exception e) {
            System.err.println("Send pure data failed to " + safeEmail() + " | " + e.getMessage());
            cleanupOnDisconnect();
            return "failed;" + e.getMessage();
        }
    }

    // room handlers
    public String joinRoom(String id, boolean isWatcher) {
        Room found = RunServer.roomManager.find(id);
        if (found == null) return "failed;Không tìm thấy phòng " + id;
        return joinRoom(found, isWatcher);
    }

    public String joinRoom(Room room, boolean isWatcher) {
        if (this.joinedRoom != null) {
            return "failed;" + Code.CANNOT_JOINROOM + Code.ALREADY_INROOM + " #" + this.joinedRoom.getId();
        }

        if (room.addClient(this, isWatcher)) {
            this.joinedRoom = room;

            // broadcast join message
            this.joinedRoom.broadcast(StreamData.Type.CHAT_ROOM + ";"
                    + CustumDateTimeFormatter.getCurrentTimeFormatted()
                    + ";SERVER;"
                    + safeNameId() + " đã vào phòng."
            );

            return "success;" + room.getId();
        }

        return "failed;" + Code.CANNOT_JOINROOM + " room.addClient trả về false";
    }

    // ============================ in-game data ============================
    public static String getEmptyInGameData() {
        return ";;";
    }

    /**
     * IMPORTANT: icon ingame đúng theo profile:
     * - luôn trả về avatar filename từ loginPlayer
     * - avatar null -> trả "" để client tự fallback default
     */
    public String getInGameData() {
        if (loginPlayer == null) return getEmptyInGameData();

        String email = (loginPlayer.getEmail() != null) ? loginPlayer.getEmail() : "";
        String nameId = loginPlayer.getNameId() != null ? loginPlayer.getNameId() : "";
        String avatar = loginPlayer.getAvatar() != null ? loginPlayer.getAvatar() : "";

        return email + ";" + nameId + ";" + avatar;
    }

    // get/set
    public boolean isFindingMatch() { return findingMatch; }
    public void setFindingMatch(boolean findingMatch) { this.findingMatch = findingMatch; }
    public void setAes(AES aes) { this.aes = aes; }
    public Player getLoginPlayer() { return loginPlayer; }
    public void setLoginPlayer(Player loginPlayer) { this.loginPlayer = loginPlayer; }
    public Client getcCompetitor() { return cCompetitor; }
    public void setcCompetitor(Client cCompetitor) { this.cCompetitor = cCompetitor; }
    public Room getJoinedRoom() { return joinedRoom; }
    public void setJoinedRoom(Room room) { this.joinedRoom = room; }
    public String getAcceptPairMatchStatus() { return acceptPairMatchStatus; }
    public void setAcceptPairMatchStatus(String acceptPairMatchStatus) { this.acceptPairMatchStatus = acceptPairMatchStatus; }
}
