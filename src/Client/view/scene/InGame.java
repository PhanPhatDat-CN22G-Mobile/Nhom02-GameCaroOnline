/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 * InGame.java - REWRITE FULL (Resizable like Chrome) + Avatar load by profile (Resource/FileSystem) + Avatar autoscale
 */
package Client.view.scene;

import Client.RunClient;
import Client.model.ChatItem;
import Client.model.PlayerInGame;
import Client.view.helper.PlayerInRoomCustomRenderer;
import Client.view.helper.ResponsiveUI;
import Shared.constant.Avatar;
import Shared.helper.CountDownTimer;
import Shared.helper.CustumDateTimeFormatter;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.text.DefaultCaret;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.concurrent.Callable;

public class InGame extends javax.swing.JFrame {

    // ===== Board size =====
    final int COLUMN = 16, ROW = 16;

    // ===== Piece icons (base -> scaled) =====
    final ImageIcon p1IconBase = new ImageIcon(Avatar.ASSET_PATH + "icons8_round_24px.png");
    final ImageIcon p2IconBase = new ImageIcon(Avatar.ASSET_PATH + "icons8_delete_24px_1.png");
    private final Image p1BaseImg = p1IconBase.getImage();
    private final Image p2BaseImg = p2IconBase.getImage();
    private ImageIcon p1IconScaled = p1IconBase;
    private ImageIcon p2IconScaled = p2IconBase;

    // ===== Avatar base images (for scaling) =====
    private Image avatar1BaseImg = null;
    private Image avatar2BaseImg = null;

    // ===== Data =====
    DefaultListModel<PlayerInGame> listPlayersModel;
    PlayerInGame player1;
    PlayerInGame player2;
    int turn = 0;

    JButton[][] btnOnBoard;
    JButton lastMove = null;

    CountDownTimer turnTimer;
    CountDownTimer matchTimer;

    // ===== UI Components (giữ đúng tên để code khác khỏi lỗi) =====
    private JPanel plBoardContainer;
    private JPanel plRightContainer;

    private JPanel plToolContainer;
    private JButton btnNewGame;
    private JButton btnUndo;
    private JButton btnLeaveRoom;

    private JPanel plPlayerContainer;
    private JPanel plPlayer;
    private JLabel lbAvatar1;
    private JLabel lbPlayerNameId1;
    private JLabel lbActive1;
    private JLabel lbVersus;
    private JLabel lbAvatar2;
    private JLabel lbPlayerNameId2;
    private JLabel lbActive2;
    private JLabel jLabel1; // O icon
    private JLabel jLabel2; // X icon

    private JPanel plTimer;
    private JLabel jLabel4;
    private JLabel jLabel5;
    private JProgressBar pgbTurnTimer;
    private JProgressBar pgbMatchTimer;

    private JTabbedPane tpChatAndViewerContainer;
    private JTextArea txaChat;
    private JTextField txChatInput;
    private JButton btnSendMessage;

    private JList<PlayerInGame> lListUser;

    // ===== Board responsive helpers =====
    private transient Timer boardResizeDebounce;
    private int lastCellSize = -1; // cell px

    // ===== Avatar responsive helpers =====
    private transient Timer avatarResizeDebounce;

    public InGame() {
        buildUI();
        bindEvents();

        // enable responsive (font/icon/padding) for whole window
        ResponsiveUI.enable(this);

        this.setLocationRelativeTo(null);

        // list user
        listPlayersModel = new DefaultListModel<>();
        lListUser.setModel(listPlayersModel);
        lListUser.setCellRenderer(new PlayerInRoomCustomRenderer());
        lListUser.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    int index = lListUser.locationToIndex(evt.getPoint());
                    if (index >= 0 && index < listPlayersModel.size()) {
                        RunClient.openScene(RunClient.SceneName.PROFILE);
                        RunClient.profileScene.loadProfileData(listPlayersModel.get(index).getEmail());
                    }
                }
            }
        });

        // board
        plBoardContainer.setLayout(new GridLayout(ROW, COLUMN));
        initBoard();

        // auto scroll chat
        ((DefaultCaret) txaChat.getCaret()).setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);

        // board responsive (square cell + scale X/O)
        installBoardResponsive();

        // avatar responsive (scale avatar according to label size)
        installAvatarResponsive();

        // close window event
        this.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        this.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (JOptionPane.showConfirmDialog(InGame.this,
                        "Bạn có chắc muốn thoát phòng?", "Thoát phòng?",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION) {
                    RunClient.socketHandler.leaveRoom();
                }
            }
        });
    }

    // ============================== BUILD UI ==============================
    private void buildUI() {
        setTitle("Caro Game");
        setResizable(true);
        setMinimumSize(new Dimension(860, 520));

        // Root layout: board center, right panel east
        getContentPane().setLayout(new BorderLayout(6, 6));

        // Board container
        plBoardContainer = new JPanel();
        plBoardContainer.setBackground(new Color(200, 200, 200));
        getContentPane().add(plBoardContainer, BorderLayout.CENTER);

        // Right container
        plRightContainer = new JPanel();
        plRightContainer.setLayout(new BoxLayout(plRightContainer, BoxLayout.Y_AXIS));
        plRightContainer.setPreferredSize(new Dimension(360, 520));
        getContentPane().add(plRightContainer, BorderLayout.EAST);

        // ===== Tools =====
        plToolContainer = new JPanel(new GridBagLayout());
        plToolContainer.setBorder(BorderFactory.createTitledBorder("Chức năng"));

        btnNewGame = new JButton("Ván mới");
        btnUndo = new JButton("Đánh lại");
        btnLeaveRoom = new JButton("Thoát phòng");

        btnNewGame.setFont(new Font("Dialog", Font.BOLD, 14));
        btnUndo.setFont(new Font("Dialog", Font.BOLD, 14));
        btnLeaveRoom.setFont(new Font("Dialog", Font.BOLD, 14));

        btnNewGame.setIcon(loadResIcon("/client/view/asset/icons8_new_file_24px.png"));
        btnUndo.setIcon(loadResIcon("/client/view/asset/icons8_undo_24px.png"));
        btnLeaveRoom.setIcon(loadResIcon("/client/view/asset/icons8_exit_sign_24px.png"));

        GridBagConstraints t = new GridBagConstraints();
        t.insets = new Insets(6, 6, 6, 6);
        t.gridy = 0; t.gridx = 0; t.weightx = 1; t.fill = GridBagConstraints.HORIZONTAL;
        plToolContainer.add(btnNewGame, t);
        t.gridx = 1;
        plToolContainer.add(btnUndo, t);
        t.gridy = 1; t.gridx = 0; t.gridwidth = 2;
        plToolContainer.add(btnLeaveRoom, t);

        plRightContainer.add(plToolContainer);

        // ===== Player + Timer container =====
        plPlayerContainer = new JPanel();
        plPlayerContainer.setLayout(new BoxLayout(plPlayerContainer, BoxLayout.Y_AXIS));
        plRightContainer.add(Box.createVerticalStrut(6));
        plRightContainer.add(plPlayerContainer);

        // Player panel
        plPlayer = new JPanel(new GridBagLayout());
        plPlayer.setBorder(BorderFactory.createTitledBorder("Người chơi"));
        plPlayerContainer.add(plPlayer);

        lbAvatar1 = new JLabel();
        lbAvatar2 = new JLabel();
        lbAvatar1.setHorizontalAlignment(SwingConstants.CENTER);
        lbAvatar2.setHorizontalAlignment(SwingConstants.CENTER);
        lbAvatar1.setOpaque(true);

        lbAvatar1.setBorder(BorderFactory.createTitledBorder("..."));
        lbAvatar2.setBorder(BorderFactory.createTitledBorder("..."));

        // default avatar
        lbAvatar1.setIcon(loadResIcon("/client/view/asset/avatar/icons8_circled_user_male_skin_type_7_96px.png"));
        lbAvatar2.setIcon(loadResIcon("/client/view/asset/avatar/icons8_circled_user_female_skin_type_7_96px.png"));

        lbPlayerNameId1 = new JLabel("Hoang", SwingConstants.CENTER);
        lbPlayerNameId2 = new JLabel("Hien", SwingConstants.CENTER);
        lbPlayerNameId1.setFont(new Font("Consolas", Font.BOLD, 14));
        lbPlayerNameId2.setFont(new Font("Consolas", Font.BOLD, 14));

        lbActive1 = new JLabel(loadResIcon("/client/view/asset/icons8_sphere_30px.png"));
        lbActive2 = new JLabel(loadResIcon("/client/view/asset/icons8_sphere_30px.png"));
        lbActive1.setVisible(false);
        lbActive2.setVisible(false);

        lbVersus = new JLabel(loadResIcon("/client/view/asset/icons8_sword_48px.png"));
        lbVersus.setHorizontalAlignment(SwingConstants.CENTER);

        jLabel1 = new JLabel(loadResIcon("/client/view/asset/icons8_round_24px.png"), SwingConstants.CENTER);
        jLabel2 = new JLabel(loadResIcon("/client/view/asset/icons8_delete_24px_1.png"), SwingConstants.CENTER);

        GridBagConstraints p = new GridBagConstraints();
        p.insets = new Insets(6, 6, 6, 6);
        p.gridy = 0; p.fill = GridBagConstraints.BOTH; p.weighty = 1;

        p.gridx = 0; p.weightx = 1;
        plPlayer.add(lbAvatar1, p);

        p.gridx = 1; p.weightx = 0;
        plPlayer.add(lbVersus, p);

        p.gridx = 2; p.weightx = 1;
        plPlayer.add(lbAvatar2, p);

        p.gridy = 1; p.fill = GridBagConstraints.HORIZONTAL; p.weighty = 0;
        p.gridx = 0;
        plPlayer.add(lbPlayerNameId1, p);
        p.gridx = 2;
        plPlayer.add(lbPlayerNameId2, p);

        // active dots row (under sword)
        JPanel activeRow = new JPanel(new BorderLayout());
        activeRow.setOpaque(false);
        activeRow.add(lbActive1, BorderLayout.WEST);
        activeRow.add(lbActive2, BorderLayout.EAST);

        p.gridy = 2; p.gridx = 1; p.fill = GridBagConstraints.NONE;
        plPlayer.add(activeRow, p);

        p.gridy = 3; p.gridx = 0; p.fill = GridBagConstraints.HORIZONTAL;
        plPlayer.add(jLabel1, p);
        p.gridx = 2;
        plPlayer.add(jLabel2, p);

        // Timer panel
        plTimer = new JPanel(new GridBagLayout());
        plTimer.setBorder(BorderFactory.createTitledBorder("Thời gian"));
        plPlayerContainer.add(Box.createVerticalStrut(6));
        plPlayerContainer.add(plTimer);

        jLabel4 = new JLabel("Nước đi");
        jLabel5 = new JLabel("Trận đấu");
        pgbTurnTimer = new JProgressBar();
        pgbMatchTimer = new JProgressBar();
        pgbTurnTimer.setStringPainted(true);
        pgbMatchTimer.setStringPainted(true);
        pgbTurnTimer.setValue(100);
        pgbMatchTimer.setValue(100);
        pgbTurnTimer.setString("Đang đợi nước đi đầu tiên..");
        pgbMatchTimer.setString("Đang đợi nước đi đầu tiên..");

        GridBagConstraints tm = new GridBagConstraints();
        tm.insets = new Insets(6, 6, 6, 6);
        tm.gridy = 0; tm.gridx = 0; tm.anchor = GridBagConstraints.WEST;
        plTimer.add(jLabel4, tm);
        tm.gridx = 1; tm.weightx = 1; tm.fill = GridBagConstraints.HORIZONTAL;
        plTimer.add(pgbTurnTimer, tm);

        tm.gridy = 1; tm.gridx = 0; tm.weightx = 0; tm.fill = GridBagConstraints.NONE;
        plTimer.add(jLabel5, tm);
        tm.gridx = 1; tm.weightx = 1; tm.fill = GridBagConstraints.HORIZONTAL;
        plTimer.add(pgbMatchTimer, tm);

        // ===== Tabs =====
        tpChatAndViewerContainer = new JTabbedPane();
        plRightContainer.add(Box.createVerticalStrut(6));
        plRightContainer.add(tpChatAndViewerContainer);

        // Chat tab
        JPanel chatTab = new JPanel(new BorderLayout(6, 6));
        txaChat = new JTextArea();
        txaChat.setEditable(false);
        JScrollPane spChat = new JScrollPane(txaChat);

        JPanel chatInput = new JPanel(new BorderLayout(6, 6));
        txChatInput = new JTextField();
        btnSendMessage = new JButton("Gửi");
        btnSendMessage.setIcon(loadResIcon("/client/view/asset/icons8_paper_plane_24px.png"));
        chatInput.add(txChatInput, BorderLayout.CENTER);
        chatInput.add(btnSendMessage, BorderLayout.EAST);

        chatTab.add(spChat, BorderLayout.CENTER);
        chatTab.add(chatInput, BorderLayout.SOUTH);

        // User tab
        JPanel userTab = new JPanel(new BorderLayout());
        lListUser = new JList<>();
        userTab.add(new JScrollPane(lListUser), BorderLayout.CENTER);

        tpChatAndViewerContainer.addTab("Nhắn tin", chatTab);
        tpChatAndViewerContainer.addTab("Người trong phòng", userTab);

        plRightContainer.add(Box.createVerticalGlue());

        pack();
    }

    private void bindEvents() {
        btnLeaveRoom.addActionListener(this::btnLeaveRoomActionPerformed);

        btnSendMessage.addActionListener(e -> sendChat());
        txChatInput.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent evt) {
                if (evt.getKeyCode() == KeyEvent.VK_ENTER) sendChat();
            }
        });

        // BẬT 2 nút này lên
        btnNewGame.addActionListener(e -> RunClient.socketHandler.requestNewGame());
        btnUndo.addActionListener(e -> RunClient.socketHandler.requestUndo());
    }

    private void sendChat() {
        String chatMsg = txChatInput.getText();
        txChatInput.setText("");
        if (chatMsg != null && !chatMsg.trim().isEmpty()) {
            RunClient.socketHandler.chatRoom(chatMsg.trim());
        }
    }

    // ===================== LOAD ICON: RESOURCE FIRST, FALLBACK FILESYSTEM =====================
    private ImageIcon loadResIcon(String path) {
        try {
            java.net.URL url = getClass().getResource(path);
            if (url != null) return new ImageIcon(url);
        } catch (Exception ignore) {}
        return null;
    }

    private Image loadAvatarImageFromProfile(String avatarFileNameOrPath) {
        // avatarFileNameOrPath thường là: "abc.png" hoặc "avatar/abc.png"
        // 1) Resource: /client/view/asset/avatar/<file>
        // 2) Resource: avatarFileNameOrPath nếu đã có /... sẵn
        // 3) FileSystem: Avatar.PATH + file
        // 4) FileSystem: Avatar.ASSET_PATH + file
        String file = (avatarFileNameOrPath == null || avatarFileNameOrPath.trim().isEmpty())
                ? Avatar.EMPTY_AVATAR
                : avatarFileNameOrPath.trim();

        // normalize (nếu lỡ có "\\")
        file = file.replace("\\", "/");

        // ---- 1) try resource standard folder
        ImageIcon ic = loadResIcon("/client/view/asset/avatar/" + file);
        if (ic != null) return ic.getImage();

        // ---- 2) try resource direct (nếu file đã dạng /client/... hoặc /avatar/...)
        if (!file.startsWith("/")) {
            ic = loadResIcon("/" + file);
        } else {
            ic = loadResIcon(file);
        }
        if (ic != null) return ic.getImage();

        // ---- 3) try filesystem Avatar.PATH
        try {
            ImageIcon fs1 = new ImageIcon(Avatar.PATH + file);
            if (fs1.getIconWidth() > 0) return fs1.getImage();
        } catch (Exception ignore) {}

        // ---- 4) try filesystem Avatar.ASSET_PATH (phòng khi bạn lưu icon/avatar chung asset path)
        try {
            ImageIcon fs2 = new ImageIcon(Avatar.ASSET_PATH + file);
            if (fs2.getIconWidth() > 0) return fs2.getImage();
        } catch (Exception ignore) {}

        // fallback: empty avatar (resource)
        ImageIcon fallback = loadResIcon("/client/view/asset/avatar/" + Avatar.EMPTY_AVATAR);
        return fallback != null ? fallback.getImage() : null;
    }

    // ===================== AVATAR RESPONSIVE (scale by label size) =====================
    private void installAvatarResponsive() {
        avatarResizeDebounce = new Timer(45, e -> applyResponsiveAvatarSizing());
        avatarResizeDebounce.setRepeats(false);

        SwingUtilities.invokeLater(this::applyResponsiveAvatarSizing);

        // Khi window resize thì avatar label size đổi -> scale lại
        this.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (avatarResizeDebounce != null) avatarResizeDebounce.restart();
            }
        });
    }

    private void applyResponsiveAvatarSizing() {
        // chỉ scale khi có base img
        if (avatar1BaseImg != null) {
            scaleAvatarToLabel(lbAvatar1, avatar1BaseImg);
        }
        if (avatar2BaseImg != null) {
            scaleAvatarToLabel(lbAvatar2, avatar2BaseImg);
        }
    }

    private void scaleAvatarToLabel(JLabel label, Image baseImg) {
        int w = Math.max(1, label.getWidth());
        int h = Math.max(1, label.getHeight());

        // trừ border/title inset chút cho đẹp
        Insets in = label.getInsets();
        int iw = Math.max(1, w - in.left - in.right - 6);
        int ih = Math.max(1, h - in.top - in.bottom - 6);

        // giữ tỉ lệ, fit vào khung
        int size = Math.min(iw, ih);
        size = Math.max(40, size); // đừng quá nhỏ

        Image scaled = baseImg.getScaledInstance(size, size, Image.SCALE_SMOOTH);
        label.setIcon(new ImageIcon(scaled));
    }

    // ===================== BOARD RESPONSIVE (SQUARE + ICON SCALE) =====================
    private void installBoardResponsive() {
        boardResizeDebounce = new Timer(45, e -> applyResponsiveBoardSizing());
        boardResizeDebounce.setRepeats(false);

        SwingUtilities.invokeLater(this::applyResponsiveBoardSizing);

        this.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (boardResizeDebounce != null) boardResizeDebounce.restart();
            }
        });
    }

    private void applyResponsiveBoardSizing() {
        if (btnOnBoard == null) return;

        int w = plBoardContainer.getWidth();
        int h = plBoardContainer.getHeight();
        if (w <= 0 || h <= 0) return;

        int cell = Math.min(w / COLUMN, h / ROW);
        cell = Math.max(18, cell);

        if (cell == lastCellSize) return;
        lastCellSize = cell;

        int iconSize = Math.max(10, (int) (cell * 0.60));
        p1IconScaled = new ImageIcon(p1BaseImg.getScaledInstance(iconSize, iconSize, Image.SCALE_SMOOTH));
        p2IconScaled = new ImageIcon(p2BaseImg.getScaledInstance(iconSize, iconSize, Image.SCALE_SMOOTH));

        Dimension d = new Dimension(cell, cell);

        for (int r = 0; r < ROW; r++) {
            for (int c = 0; c < COLUMN; c++) {
                JButton b = btnOnBoard[r][c];
                if (b == null) continue;

                b.setPreferredSize(d);
                b.setMinimumSize(d);
                b.setMaximumSize(d);

                String stateEmail = b.getActionCommand();
                if (stateEmail != null && !stateEmail.isEmpty()) {
                    if (player1 != null && stateEmail.equals(player1.getEmail())) b.setIcon(p1IconScaled);
                    else b.setIcon(p2IconScaled);
                }
            }
        }

        plBoardContainer.revalidate();
        plBoardContainer.repaint();
    }
    // ================================================================================

    // ============================== GAME METHODS (GIỮ API) ==============================
    public void setPlayerInGame(PlayerInGame p1, PlayerInGame p2) {
        player1 = p1;
        player2 = p2;

        // player 1
        lbPlayerNameId1.setText(p1.getNameId());
        avatar1BaseImg = loadAvatarImageFromProfile(p1.getAvatar());
        if (avatar1BaseImg != null) {
            scaleAvatarToLabel(lbAvatar1, avatar1BaseImg);
        } else {
            lbAvatar1.setIcon(new ImageIcon(Avatar.PATH + Avatar.EMPTY_AVATAR));
        }

        // player 2
        lbPlayerNameId2.setText(p2.getNameId());
        avatar2BaseImg = loadAvatarImageFromProfile(p2.getAvatar());
        if (avatar2BaseImg != null) {
            scaleAvatarToLabel(lbAvatar2, avatar2BaseImg);
        } else {
            lbAvatar2.setIcon(new ImageIcon(Avatar.PATH + Avatar.EMPTY_AVATAR));
        }

        // reset turn
        lbActive1.setVisible(false);
        lbActive2.setVisible(false);

        ((TitledBorder) lbAvatar1.getBorder()).setTitle("...");
        ((TitledBorder) lbAvatar2.getBorder()).setTitle("...");
        lbAvatar1.repaint();
        lbAvatar2.repaint();

        SwingUtilities.invokeLater(() -> {
            applyResponsiveAvatarSizing();
            applyResponsiveBoardSizing();
        });
    }

    public void setListUser(ArrayList<PlayerInGame> list) {
        listPlayersModel.clear();
        for (PlayerInGame p : list) listPlayersModel.addElement(p);
    }

    public void setWin(String winEmail) {
        if (matchTimer != null) matchTimer.pause();
        if (turnTimer != null) turnTimer.pause();

        if (winEmail == null) {
            addChat(new ChatItem("[]", "KẾT QUẢ", "HÒA"));
            JOptionPane.showMessageDialog(this, "Trận đấu kết thúc với tỉ số HÒA.", "HÒA", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String myEmail = RunClient.socketHandler.getLoginEmail();

        if (winEmail.equals(myEmail)) {
            addChat(new ChatItem("[]", "KẾT QUẢ", "Bạn đã thắng"));
            JOptionPane.showMessageDialog(this, "Chúc mừng. Bạn đã chiến thắng.", "Chiến thắng", JOptionPane.INFORMATION_MESSAGE);

        } else if ((player1 != null && myEmail.equals(player1.getEmail())) || (player2 != null && myEmail.equals(player2.getEmail()))) {
            addChat(new ChatItem("[]", "KẾT QUẢ", "Bạn đã thua"));
            JOptionPane.showMessageDialog(this, "Rất tiếc. Bạn đã thua cuộc.", "Thua cuộc", JOptionPane.INFORMATION_MESSAGE);

        } else {
            String nameId;
            if (player1 != null && player1.getEmail().equals(winEmail)) nameId = player1.getNameId();
            else nameId = (player2 != null ? player2.getNameId() : "???");

            addChat(new ChatItem("[]", "KẾT QUẢ", "Người chơi " + nameId + " đã thắng"));
            JOptionPane.showMessageDialog(this, "Người chơi " + nameId + " đã thắng", "Kết quả", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    public void startGame(int turnTimeLimit, int matchTimeLimit) {
        turnTimer = new CountDownTimer(turnTimeLimit);
        turnTimer.setTimerCallBack(
                null,
                (Callable) () -> {
                    pgbTurnTimer.setValue(100 * turnTimer.getCurrentTick() / turnTimer.getTimeLimit());
                    pgbTurnTimer.setString(CustumDateTimeFormatter.secondsToMinutes(turnTimer.getCurrentTick()));
                    return null;
                },
                1
        );

        matchTimer = new CountDownTimer(matchTimeLimit);
        matchTimer.setTimerCallBack(
                null,
                (Callable) () -> {
                    pgbMatchTimer.setValue(100 * matchTimer.getCurrentTick() / matchTimer.getTimeLimit());
                    pgbMatchTimer.setString(CustumDateTimeFormatter.secondsToMinutes(matchTimer.getCurrentTick()));
                    return null;
                },
                1
        );
    }

    public void setTurnTimerTick(int value) {
        if (turnTimer != null) turnTimer.setCurrentTick(value);
    }

    public void setMatchTimerTick(int value) {
        if (matchTimer != null) matchTimer.setCurrentTick(value);
    }

    public void setTurn(String email) {
        if (player1 != null && player1.getEmail().equals(email)) {
            if (turnTimer != null) turnTimer.restart();
            turn = 1;
            lbActive1.setVisible(true);
            lbActive2.setVisible(false);

            ((TitledBorder) lbAvatar1.getBorder()).setTitle("Đang đánh..");
            ((TitledBorder) lbAvatar2.getBorder()).setTitle("Chờ");
            lbAvatar1.repaint();
            lbAvatar2.repaint();
        }

        if (player2 != null && player2.getEmail().equals(email)) {
            if (turnTimer != null) turnTimer.restart();
            turn = 2;
            lbActive1.setVisible(false);
            lbActive2.setVisible(true);

            ((TitledBorder) lbAvatar1.getBorder()).setTitle("Chờ");
            ((TitledBorder) lbAvatar2.getBorder()).setTitle("Đang đánh..");
            lbAvatar1.repaint();
            lbAvatar2.repaint();
        }
    }

    public void changeTurnFrom(String email) {
        if (player1 != null && email.equals(player1.getEmail())) setTurn(player2.getEmail());
        else if (player2 != null) setTurn(player1.getEmail());
    }

    public void initBoard() {
        plBoardContainer.removeAll();
        btnOnBoard = new JButton[ROW][COLUMN];

        for (int r = 0; r < ROW; r++) {
            for (int c = 0; c < COLUMN; c++) {
                btnOnBoard[r][c] = createBoardButton(r, c);
                plBoardContainer.add(btnOnBoard[r][c]);
            }
        }

        SwingUtilities.invokeLater(this::applyResponsiveBoardSizing);
    }

    public void setLastMove(int row, int column) {
        lastMove = btnOnBoard[row][column];
    }

    public void addPoint(int row, int column, String email) {
        if (lastMove != null) lastMove.setBackground(new Color(180, 180, 180));

        lastMove = btnOnBoard[row][column];
        lastMove.setBackground(Color.yellow);
        lastMove.setActionCommand(email);

        if (player1 != null && email.equals(player1.getEmail())) lastMove.setIcon(p1IconScaled);
        else lastMove.setIcon(p2IconScaled);
    }

    public void removePoint(int row, int column) {
        btnOnBoard[row][column].setIcon(null);
        btnOnBoard[row][column].setActionCommand("");
    }

    public void clickOnBoard(int row, int column) {
        String myEmail = RunClient.socketHandler.getLoginEmail();
        if (player1 == null || player2 == null) return;

        if (myEmail.equals(player1.getEmail()) || myEmail.equals(player2.getEmail())) {
            RunClient.socketHandler.move(row, column);
        }
    }

    public JButton createBoardButton(int row, int column) {
        JButton b = new JButton();
        b.setFocusPainted(false);
        b.setBackground(new Color(180, 180, 180));
        b.setActionCommand("");

        b.setMargin(new Insets(0, 0, 0, 0));
        b.setIconTextGap(0);
        b.setHorizontalAlignment(SwingConstants.CENTER);
        b.setVerticalAlignment(SwingConstants.CENTER);

        b.addActionListener((ActionEvent e) -> clickOnBoard(row, column));

        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent evt) {
                if (b.getActionCommand().equals("")) {
                    String myEmail = RunClient.socketHandler.getLoginEmail();

                    if (player1 != null && myEmail.equals(player1.getEmail()) && (turn == 1 || turn == 0)) {
                        b.setIcon(p1IconScaled);
                    }
                    if (player2 != null && myEmail.equals(player2.getEmail()) && (turn == 2 || turn == 0)) {
                        b.setIcon(p2IconScaled);
                    }
                }
            }

            @Override
            public void mouseExited(MouseEvent evt) {
                if (b.getActionCommand().equals("")) b.setIcon(null);
            }
        });

        return b;
    }

    public void addChat(ChatItem c) {
        txaChat.append(c.toString() + "\n");
    }

    private void btnLeaveRoomActionPerformed(java.awt.event.ActionEvent evt) {
        if (JOptionPane.showConfirmDialog(this,
                "Bạn có chắc muốn thoát phòng?", "Warning",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION) {
            RunClient.socketHandler.leaveRoom();
        }
    }

    public void resetBoardUI() {
        if (btnOnBoard == null) return;

        // clear all cells
        for (int r = 0; r < ROW; r++) {
            for (int c = 0; c < COLUMN; c++) {
                JButton b = btnOnBoard[r][c];
                if (b == null) continue;
                b.setIcon(null);
                b.setActionCommand("");
                b.setBackground(new Color(180, 180, 180));
            }
        }

        // clear last highlight
        lastMove = null;

        // reset turn indicators (optional)
        turn = 0;
        lbActive1.setVisible(false);
        lbActive2.setVisible(false);

        plBoardContainer.revalidate();
        plBoardContainer.repaint();
    }


    // ============================== MAIN (test) ==============================
    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignore) {}

        EventQueue.invokeLater(() -> new InGame().setVisible(true));
    }
}
