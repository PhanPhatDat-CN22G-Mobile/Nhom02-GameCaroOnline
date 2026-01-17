/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package Client.controller;

import Client.RunClient;
import Client.model.ChatItem;
import Client.model.PlayerInGame;
import Client.model.ProfileData;
import Client.view.scene.MainMenu;
import Shared.constant.StreamData;
import Shared.helper.MyHash;
import Shared.security.AES;
import Shared.security.RSA;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Stack;
import java.util.Vector;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class SocketHandler {

    private Socket s;
    private DataInputStream dis;
    private DataOutputStream dos;

    private String loginEmail = null; // lưu tài khoản đăng nhập hiện tại
    private String roomId = null;     // lưu room hiện tại

    private Thread listener = null;
    private AES aes;

    // undo history (client-side fallback)
    private final Stack<int[]> moveHistory = new Stack<>();

    private final Object sendLock = new Object();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean userClosed = new AtomicBoolean(false);

    // ================= CONNECT =================

    public String connect(String addr, int port) {
        try {
            InetAddress ip = InetAddress.getByName(addr);

            closeSilently(true);

            s = new Socket();
            s.connect(new InetSocketAddress(ip, port), 4000);
            System.out.println("Connected to " + ip + ":" + port + ", localport:" + s.getLocalPort());

            dis = new DataInputStream(s.getInputStream());
            dos = new DataOutputStream(s.getOutputStream());

            running.set(true);
            listener = new Thread(this::listen, "client-listener-" + s.getLocalPort());
            listener.setDaemon(true);
            listener.start();

            initSecurityAES();
            return "success";

        } catch (IOException e) {
            closeSilently(true);
            return "failed;" + e.getMessage();
        }
    }

    private void listen() {
        while (running.get()) {
            try {
                String received = dis.readUTF();

                if (aes != null) {
                    received = aes.decrypt(received);
                }

                System.out.println("RECEIVED: " + received);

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
                        onReceiveResultPairMatch(received);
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

                    case CLOSE_ROOM:
                        onReceiveCloseRoom(received);
                        break;

                    case GET_PROFILE:
                        onReceiveGetProfile(received);
                        break;

                    case EDIT_PROFILE:
                        onReceivedEditProfile(received);
                        break;

                    case CHANGE_PASSWORD:
                        onReceiveChangePassword(received);
                        break;

                    case GAME_EVENT:
                        onReceiveGameEvent(received);
                        break;

                    case EXIT:
                        running.set(false);
                        break;

                    default:
                        // ignore unknown
                        break;
                }

            } catch (IOException ex) {
                if (running.get()) {
                    Logger.getLogger(SocketHandler.class.getName()).log(Level.SEVERE, null, ex);
                }
                running.set(false);
            }
        }

        closeSilently(false);

        if (!userClosed.get()) {
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(null, "Mất kết nối tới server", "Lỗi", JOptionPane.ERROR_MESSAGE);
                RunClient.closeAllScene();
                RunClient.openScene(RunClient.SceneName.CONNECTSERVER);
            });
        }
    }

    // ================= SECURITY =================

    private void initSecurityAES() {
        aes = new AES();

        RSA clientSideRSA = new RSA().preparePublicKey("publicKey");
        String aesKey = aes.getSecretKey();
        String aesKeyEncrypted = clientSideRSA.encrypt(aesKey);

        sendPureData(StreamData.Type.AESKEY.name() + ";" + aesKeyEncrypted);
    }

    // ================= GAME FEATURES (NEW) =================
    // InGame sẽ gọi 2 hàm này khi bấm nút

    /**
     * VÁN MỚI: yêu cầu server reset bàn + timer + turn cho cả 2 người
     */
    public void newGame() {
        sendGameEvent(StreamData.Type.NEW_GAME.name());
    }

    /**
     * ĐÁNH LẠI: yêu cầu server undo 1 nước (hoặc server tự quyết theo luật)
     */
    public void undo() {
        sendGameEvent(StreamData.Type.UNDO.name());
    }

    // ================= LISTEN EVENTS =================

    private void onReceiveAESKey(String received) {
        SwingUtilities.invokeLater(() -> {
            RunClient.closeScene(RunClient.SceneName.CONNECTSERVER);
            RunClient.openScene(RunClient.SceneName.LOGIN);
        });
    }

    private void onReceiveLogin(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];

        SwingUtilities.invokeLater(() -> {
            RunClient.loginScene.setLoading(false);

            if ("failed".equals(status)) {
                String failedMsg = splitted[2];
                JOptionPane.showMessageDialog(RunClient.loginScene, failedMsg, "Lỗi", JOptionPane.ERROR_MESSAGE);

            } else if ("success".equals(status)) {
                this.loginEmail = splitted[2];

                RunClient.closeScene(RunClient.SceneName.LOGIN);
                RunClient.openScene(RunClient.SceneName.MAINMENU);
                listRoom();
            }
        });
    }

    private void onReceiveSignup(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];

        SwingUtilities.invokeLater(() -> {
            RunClient.signupScene.setLoading(false);

            if ("failed".equals(status)) {
                String failedMsg = splitted[2];
                JOptionPane.showMessageDialog(RunClient.signupScene, failedMsg, "Lỗi", JOptionPane.ERROR_MESSAGE);

            } else if ("success".equals(status)) {
                JOptionPane.showMessageDialog(RunClient.signupScene, "Đăng ký thành công", "Thành công", JOptionPane.INFORMATION_MESSAGE);
                RunClient.closeScene(RunClient.SceneName.SIGNUP);
                RunClient.openScene(RunClient.SceneName.LOGIN);
            }
        });
    }

    private void onReceiveLogout(String received) {
        this.loginEmail = null;

        SwingUtilities.invokeLater(() -> {
            RunClient.closeAllScene();
            RunClient.openScene(RunClient.SceneName.LOGIN);
        });
    }

    private void onReceiveListRoom(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];
        if (!"success".equals(status)) return;

        int roomCount = Integer.parseInt(splitted[2]);

        Vector vheader = new Vector();
        vheader.add("Mã");
        vheader.add("Cặp đấu");
        vheader.add("Số người");

        Vector vdata = new Vector();

        for (int i = 3; i < roomCount + 3; i += 3) {
            String roomId = splitted[i];
            String title = splitted[i + 1];
            String clientCount = splitted[i + 2];

            Vector vrow = new Vector();
            vrow.add(roomId);
            vrow.add(title);
            vrow.add(clientCount);

            vdata.add(vrow);
        }

        SwingUtilities.invokeLater(() -> RunClient.mainMenuScene.setListRoom(vdata, vheader));
    }

    private void onReceiveListOnline(String received) {
        // TODO
    }

    private void onReceiveCreateRoom(String received) {
        // TODO
    }

    private void onReceiveJoinRoom(String received) {
        String[] splitted = received.split(";");
        String roomId = splitted[2];

        this.roomId = roomId;

        SwingUtilities.invokeLater(() -> {
            RunClient.closeScene(RunClient.SceneName.MAINMENU);
            RunClient.openScene(RunClient.SceneName.INGAME);
            RunClient.inGameScene.setTitle("Phòng #" + roomId);

            dataRoom(roomId);
        });
    }

    private void onReceiveWatchRoom(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];

        if ("failed".equals(status)) {
            String failedMsg = splitted[2];
            SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(RunClient.mainMenuScene, failedMsg, "Lỗi", JOptionPane.ERROR_MESSAGE)
            );
        } else if ("success".equals(status)) {
            onReceiveJoinRoom(received);
        }
    }

    private void onReceiveFindMatch(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];

        SwingUtilities.invokeLater(() -> {
            if ("failed".equals(status)) {
                JOptionPane.showMessageDialog(RunClient.mainMenuScene, splitted[2], "Lỗi", JOptionPane.ERROR_MESSAGE);
            } else if ("success".equals(status)) {
                RunClient.mainMenuScene.setDisplayState(MainMenu.State.FINDING_MATCH);
            }
        });
    }

    private void onReceiveCancelFindMatch(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];

        SwingUtilities.invokeLater(() -> {
            if ("failed".equals(status)) {
                JOptionPane.showMessageDialog(RunClient.mainMenuScene, splitted[2], "Lỗi", JOptionPane.ERROR_MESSAGE);
            } else if ("success".equals(status)) {
                RunClient.mainMenuScene.setDisplayState(MainMenu.State.DEFAULT);
            }
        });
    }

    private void onReceiveRequestPairMatch(String received) {
        String[] splitted = received.split(";");
        String competitorName = splitted[1];
        SwingUtilities.invokeLater(() -> RunClient.mainMenuScene.foundMatch(competitorName));
    }

    private void onReceiveResultPairMatch(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];

        SwingUtilities.invokeLater(() -> {
            RunClient.mainMenuScene.setDisplayState(MainMenu.State.DEFAULT);

            if ("failed".equals(status)) {
                JOptionPane.showMessageDialog(RunClient.mainMenuScene, splitted[2], "Không thể ghép trận", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void onReceiveDataRoom(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];

        if (!"success".equals(status)) {
            SwingUtilities.invokeLater(() ->
                    JOptionPane.showMessageDialog(RunClient.mainMenuScene,
                            splitted.length > 2 ? splitted[2] : "Lỗi không xác định",
                            "Không lấy được dữ liệu phòng", JOptionPane.ERROR_MESSAGE)
            );
            return;
        }

        int index = 2;

        PlayerInGame p1 = new PlayerInGame(splitted[index++], splitted[index++], splitted[index++]);
        PlayerInGame p2 = new PlayerInGame(splitted[index++], splitted[index++], splitted[index++]);

        int playersCount = Integer.parseInt(splitted[index++]);
        ArrayList<PlayerInGame> listUser = new ArrayList<>();
        for (int i = 0; i < playersCount; i++) {
            listUser.add(new PlayerInGame(splitted[index++], splitted[index++], splitted[index++]));
        }

        int matchTimerLimit = Integer.parseInt(splitted[index++]);
        int matchTimerTick  = Integer.parseInt(splitted[index++]);
        int turnTimerLimit  = Integer.parseInt(splitted[index++]);
        int turnTimerTick   = Integer.parseInt(splitted[index++]);

        int historyCount = Integer.parseInt(splitted[index++]);

        final int startIndexHistory = index;
        final String[] dataCopy = splitted;

        // reset local history
        moveHistory.clear();

        SwingUtilities.invokeLater(() -> {
            // QUAN TRỌNG: clear bàn trước khi vẽ history mới
            RunClient.inGameScene.resetBoardUI();

            RunClient.inGameScene.setPlayerInGame(p1, p2);
            RunClient.inGameScene.setListUser(listUser);

            RunClient.inGameScene.startGame(turnTimerLimit, matchTimerLimit);
            RunClient.inGameScene.setTurnTimerTick(turnTimerTick);
            RunClient.inGameScene.setMatchTimerTick(matchTimerTick);

            int idx = startIndexHistory;
            for (int i = 0; i < historyCount; i++) {
                int r = Integer.parseInt(dataCopy[idx++]);
                int c = Integer.parseInt(dataCopy[idx++]);
                String email = dataCopy[idx++];

                RunClient.inGameScene.addPoint(r, c, email);
                moveHistory.push(new int[]{r, c});
            }

            if (historyCount > 0) {
                RunClient.inGameScene.changeTurnFrom(dataCopy[idx - 1]);
            }
        });
    }

    private void onReceiveChatRoom(String received) {
        String[] splitted = received.split(";");
        ChatItem c = new ChatItem(splitted[1], splitted[2], splitted[3]);
        SwingUtilities.invokeLater(() -> RunClient.inGameScene.addChat(c));
    }

    private void onReceiveLeaveRoom(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];

        SwingUtilities.invokeLater(() -> {
            if ("failed".equals(status)) {
                JOptionPane.showMessageDialog(RunClient.inGameScene, splitted[2], "Không thể thoát phòng", JOptionPane.ERROR_MESSAGE);
            } else if ("success".equals(status)) {
                RunClient.closeScene(RunClient.SceneName.INGAME);
                RunClient.openScene(RunClient.SceneName.MAINMENU);
                listRoom();
            }
        });
    }

    private void onReceiveCloseRoom(String received) {
        String[] splitted = received.split(";");
        String reason = splitted[1];

        SwingUtilities.invokeLater(() -> {
            RunClient.closeScene(RunClient.SceneName.INGAME);
            RunClient.openScene(RunClient.SceneName.MAINMENU);

            JOptionPane.showMessageDialog(
                    RunClient.profileScene,
                    "Phòng " + this.roomId + " đã đóng do " + reason,
                    "Đóng",
                    JOptionPane.INFORMATION_MESSAGE
            );

            this.roomId = null;
        });
    }

    private void onReceiveGetProfile(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];

        SwingUtilities.invokeLater(() -> {
            RunClient.profileScene.setLoading(false);

            if ("failed".equals(status)) {
                JOptionPane.showMessageDialog(RunClient.profileScene, splitted[2], "Lỗi", JOptionPane.ERROR_MESSAGE);
            } else if ("success".equals(status)) {
                ProfileData p = new ProfileData(
                        Integer.parseInt(splitted[2]),
                        splitted[3],
                        splitted[4],
                        splitted[5],
                        splitted[6],
                        Integer.parseInt(splitted[7]),
                        Integer.parseInt(splitted[8]),
                        Integer.parseInt(splitted[9]),
                        Integer.parseInt(splitted[10]),
                        Integer.parseInt(splitted[11]),
                        Integer.parseInt(splitted[12]),
                        Integer.parseInt(splitted[13]),
                        Float.parseFloat(splitted[14])
                );
                RunClient.profileScene.setProfileData(p);
            }
        });
    }

    private void onReceivedEditProfile(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];

        SwingUtilities.invokeLater(() -> {
            RunClient.profileScene.setProfileSaveLoading(false);

            if ("failed".equals(status)) {
                JOptionPane.showMessageDialog(RunClient.profileScene, splitted[2], "Lỗi", JOptionPane.ERROR_MESSAGE);
            } else if ("success".equals(status)) {
                JOptionPane.showMessageDialog(RunClient.profileScene, "Đổi thông tin thành công", "Thành công", JOptionPane.INFORMATION_MESSAGE);

                this.loginEmail = splitted[2];
                getProfile(this.loginEmail);
            }
        });
    }

    private void onReceiveChangePassword(String received) {
        String[] splitted = received.split(";");
        String status = splitted[1];

        SwingUtilities.invokeLater(() -> {
            RunClient.changePasswordScene.setLoading(false);

            if ("failed".equals(status)) {
                JOptionPane.showMessageDialog(RunClient.changePasswordScene, splitted[2], "Lỗi", JOptionPane.ERROR_MESSAGE);
            } else if ("success".equals(status)) {
                RunClient.closeScene(RunClient.SceneName.CHANGEPASSWORD);
                JOptionPane.showMessageDialog(RunClient.changePasswordScene, "Đổi mật khẩu thành công", "Thành công", JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }

    // ================= GAME EVENT =================
    public void onReceiveGameEvent(String received) {
        String[] splitted = received.split(";");
        StreamData.Type gameEventType = StreamData.getType(splitted[1]);

        SwingUtilities.invokeLater(() -> {
            switch (gameEventType) {

                case START: {
                    int turnTimeLimit = Integer.parseInt(splitted[2]);
                    int matchTimeLimit = Integer.parseInt(splitted[3]);
                    RunClient.inGameScene.startGame(turnTimeLimit, matchTimeLimit);
                    break;
                }

                case MOVE: {
                    int row = Integer.parseInt(splitted[2]);
                    int column = Integer.parseInt(splitted[3]);
                    String _email = splitted[4];

                    RunClient.inGameScene.addPoint(row, column, _email);
                    RunClient.inGameScene.changeTurnFrom(_email);
                    moveHistory.push(new int[]{row, column});
                    break;
                }

                case WIN: {
                    String winEmail = splitted[2];
                    RunClient.inGameScene.setWin(winEmail);
                    break;
                }

                case TURN_TICK: {
                    int turnValue = Integer.parseInt(splitted[2]);
                    RunClient.inGameScene.setTurnTimerTick(turnValue);
                    break;
                }

                case TURN_TIMER_END: {
                    String winnerEmail = splitted[2];
                    RunClient.inGameScene.setWin(winnerEmail);
                    break;
                }

                case MATCH_TICK: {
                    int matchValue = Integer.parseInt(splitted[2]);
                    RunClient.inGameScene.setMatchTimerTick(matchValue);
                    break;
                }

                case MATCH_TIMER_END: {
                    RunClient.inGameScene.setWin(null);
                    break;
                }

                // ===================== NEW GAME FLOW =====================
                case NEW_GAME: {
                    // server báo có người yêu cầu NEW_GAME: GAME_EVENT;NEW_GAME;<requesterEmail>
                    String requesterEmail = (splitted.length >= 3) ? splitted[2] : "";
                    String myEmail = RunClient.socketHandler.getLoginEmail();

                    // Nếu là mình bấm -> chỉ chờ đối thủ, không popup
                    if (requesterEmail != null && requesterEmail.equals(myEmail)) {
                        // optional: show message
                        // JOptionPane.showMessageDialog(RunClient.inGameScene, "Đã gửi yêu cầu ván mới, chờ đối thủ...");
                        break;
                    }

                    int choice = JOptionPane.showConfirmDialog(
                            RunClient.inGameScene,
                            "Đối thủ yêu cầu tạo VÁN MỚI. Bạn có đồng ý không?",
                            "Yêu cầu ván mới",
                            JOptionPane.YES_NO_OPTION
                    );
                    respondNewGame(choice == JOptionPane.YES_OPTION);
                    break;
                }

                case NEW_GAME_ACCEPT: {
                    // GAME_EVENT;NEW_GAME_ACCEPT;yes/no;<requesterEmail or reason...>
                    String answer = (splitted.length >= 3) ? splitted[2] : "no";

                    if ("yes".equalsIgnoreCase(answer)) {
                        // server sẽ gửi DATA_ROOM mới, nhưng reload thêm cũng ok
                        if (roomId != null) dataRoom(roomId);
                    } else {
                        JOptionPane.showMessageDialog(
                                RunClient.inGameScene,
                                "Đối thủ từ chối tạo ván mới.",
                                "Thông báo",
                                JOptionPane.INFORMATION_MESSAGE
                        );
                    }
                    break;
                }

                // ===================== UNDO FLOW =====================
                case UNDO: {
                    // server báo có người yêu cầu UNDO: GAME_EVENT;UNDO;<requesterEmail>
                    String requesterEmail = (splitted.length >= 3) ? splitted[2] : "";
                    String myEmail = RunClient.socketHandler.getLoginEmail();

                    if (requesterEmail != null && requesterEmail.equals(myEmail)) {
                        // mình bấm -> chờ đối thủ
                        break;
                    }

                    int choice = JOptionPane.showConfirmDialog(
                            RunClient.inGameScene,
                            "Đối thủ yêu cầu ĐÁNH LẠI (undo). Bạn có đồng ý không?",
                            "Yêu cầu đánh lại",
                            JOptionPane.YES_NO_OPTION
                    );
                    respondUndo(choice == JOptionPane.YES_OPTION);
                    break;
                }

                case UNDO_ACCEPT: {
                    String answer = (splitted.length >= 3) ? splitted[2] : "no";

                    if ("yes".equalsIgnoreCase(answer)) {
                        if (roomId != null) dataRoom(roomId);
                    } else {
                        // log của bạn có: UNDO_ACCEPT;no;SERVER_UNDO_FAILED
                        String reason = (splitted.length >= 4) ? splitted[3] : "Đối thủ từ chối.";
                        JOptionPane.showMessageDialog(
                                RunClient.inGameScene,
                                "Không thể undo: " + reason,
                                "Thông báo",
                                JOptionPane.INFORMATION_MESSAGE
                        );
                    }
                    break;
                }

                default:
                    break;
            }
        });
    }

    // ================= FUNCTIONS =================

    public void login(String email, String password) {
        String passwordHash = MyHash.hash(password);
        sendData(StreamData.Type.LOGIN.name() + ";" + email + ";" + passwordHash);
    }

    public void signup(String email, String password, String name, String gender, int yearOfBirth, String avatar) {
        String data = StreamData.Type.SIGNUP.name() + ";"
                + email + ";"
                + MyHash.hash(password) + ";"
                + avatar + ";"
                + name + ";"
                + gender + ";"
                + yearOfBirth;
        sendData(data);
    }
    // ===== NEW GAME / UNDO (REQUEST + ACCEPT) =====

    public void requestNewGame() {
        sendGameEvent(StreamData.Type.NEW_GAME.name());
    }

    public void respondNewGame(boolean accept) {
        sendGameEvent(StreamData.Type.NEW_GAME_ACCEPT.name() + ";" + (accept ? "yes" : "no"));
    }

    public void requestUndo() {
        sendGameEvent(StreamData.Type.UNDO.name());
    }

    public void respondUndo(boolean accept) {
        sendGameEvent(StreamData.Type.UNDO_ACCEPT.name() + ";" + (accept ? "yes" : "no"));
    }

    public void logout() {
        sendData(StreamData.Type.LOGOUT.name());
    }

    public void listRoom() {
        sendData(StreamData.Type.LIST_ROOM.name());
    }

    public void watchRoom(String roomId) {
        sendData(StreamData.Type.WATCH_ROOM.name() + ";" + roomId);
    }

    public void findMatch() {
        sendData(StreamData.Type.FIND_MATCH.name());
    }

    public void cancelFindMatch() {
        sendData(StreamData.Type.CANCEL_FIND_MATCH.name());
    }

    public void declinePairMatch() {
        sendData(StreamData.Type.REQUEST_PAIR_MATCH.name() + ";no");
    }

    public void acceptPairMatch() {
        sendData(StreamData.Type.REQUEST_PAIR_MATCH.name() + ";yes");
    }

    public void dataRoom(String roomId) {
        sendData(StreamData.Type.DATA_ROOM.name() + ";" + roomId);
    }

    public void chatRoom(String chatMsg) {
        sendData(StreamData.Type.CHAT_ROOM.name() + ";" + chatMsg);
    }

    public void leaveRoom() {
        sendData(StreamData.Type.LEAVE_ROOM.name());
    }

    public void changePassword(String oldPassword, String newPassword) {
        String oldPasswordHash = MyHash.hash(oldPassword);
        String newPasswordHash = MyHash.hash(newPassword);
        sendData(StreamData.Type.CHANGE_PASSWORD.name() + ";" + oldPasswordHash + ";" + newPasswordHash);
    }

    public void getProfile(String email) {
        sendData(StreamData.Type.GET_PROFILE.name() + ";" + email);
    }

    public void editProfile(String newEmail, String name, String avatar, String yearOfBirth, String gender) {
        String data = StreamData.Type.EDIT_PROFILE + ";"
                + newEmail + ";"
                + name + ";"
                + avatar + ";"
                + yearOfBirth + ";"
                + gender;
        sendData(data);
    }

    // ======== GAME =========

    public void sendGameEvent(String gameEventData) {
        sendData(StreamData.Type.GAME_EVENT.name() + ";" + gameEventData);
    }

    public void move(int x, int y) {
        sendGameEvent(StreamData.Type.MOVE.name() + ";" + x + ";" + y);
    }

    public void sendPureData(String data) {
        synchronized (sendLock) {
            try {
                if (dos != null) dos.writeUTF(data);
            } catch (IOException ex) {
                Logger.getLogger(SocketHandler.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void sendData(String data) {
        synchronized (sendLock) {
            try {
                if (dos == null) return;

                if (aes == null) {
                    dos.writeUTF(data);
                    return;
                }

                String encrypted = aes.encrypt(data);
                dos.writeUTF(encrypted);

            } catch (IOException ex) {
                Logger.getLogger(SocketHandler.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }

    public void close() {
        userClosed.set(true);
        running.set(false);
        closeSilently(true);
    }

    private void closeSilently(boolean interruptListener) {
        if (interruptListener && listener != null) {
            try { listener.interrupt(); } catch (Exception ignored) {}
        }
        try { if (dis != null) dis.close(); } catch (Exception ignored) {}
        try { if (dos != null) dos.close(); } catch (Exception ignored) {}
        try { if (s != null) s.close(); } catch (Exception ignored) {}

        dis = null;
        dos = null;
        s = null;
        aes = null;
    }

    public String getLoginEmail() {
        return loginEmail;
    }

    public void setLoginEmail(String email) {
        this.loginEmail = email;
    }
}
