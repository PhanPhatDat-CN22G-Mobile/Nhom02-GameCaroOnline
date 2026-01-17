/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package Client.view.scene;

import Client.RunClient;
import Client.view.helper.ResponsiveUI;

import java.awt.Cursor;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 *
 * @author Phat Dat < dat at 05.phatdat@gmail.com >
 */
public class ConnectServer extends javax.swing.JFrame {

    private volatile boolean loading = false;

    /**
     * Creates new form ConnectServer
     */
    public ConnectServer() {
        initComponents();

        // ===== QUAN TRỌNG: enable responsive NGAY SAU initComponents() =====
        ResponsiveUI.enable(this);

        this.setLocationRelativeTo(null);
        this.setTitle("Kết nối");

        // default hidden
        pgbLoading.setVisible(false);

        // Enter -> connect
        txIP.addActionListener(e -> doConnect());
        txPort.addActionListener(e -> doConnect());

        btnConnect.addActionListener(e -> doConnect());
    }

    // ============================ UI HELPERS ============================
    public void setLoading(boolean isLoading, String btnTextWhenLoading) {
        loading = isLoading;

        SwingUtilities.invokeLater(() -> {
            pgbLoading.setVisible(isLoading);

            txIP.setEnabled(!isLoading);
            txPort.setEnabled(!isLoading);

            btnConnect.setEnabled(!isLoading);
            btnConnect.setText(isLoading
                    ? (btnTextWhenLoading == null ? "Đang xử lý..." : btnTextWhenLoading)
                    : "Kết nối");

            setCursor(isLoading
                    ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR)
                    : Cursor.getDefaultCursor());
        });
    }

    private void showError(String title, String msg) {
        JOptionPane.showMessageDialog(this, msg, title, JOptionPane.ERROR_MESSAGE);
    }
    // ===================================================================

    // ============================ LOGIC ================================
    private void doConnect() {
        if (loading) return;

        final String ip = txIP.getText() != null ? txIP.getText().trim() : "";
        final String portStr = txPort.getText() != null ? txPort.getText().trim() : "";

        if (ip.isEmpty()) {
            showError("Sai IP", "IP không được để trống");
            txIP.requestFocusInWindow();
            txIP.selectAll();
            return;
        }

        final int port;
        try {
            port = Integer.parseInt(portStr);
        } catch (NumberFormatException e) {
            showError("Sai port", "Port phải là số nguyên");
            txPort.requestFocusInWindow();
            txPort.selectAll();
            return;
        }

        // bạn muốn cho phép port 0 thì đổi điều kiện thành (port < 0 || port > 65535)
        if (port <= 0 || port > 65535) {
            showError("Sai port", "Port phải từ 1 - 65535");
            txPort.requestFocusInWindow();
            txPort.selectAll();
            return;
        }

        connectAsync(ip, port);
    }

    private void connectAsync(String ip, int port) {
        // show loading
        setLoading(true, "Đang kết nối...");

        Thread t = new Thread(() -> {
            String result;
            try {
                result = RunClient.socketHandler.connect(ip, port);
            } catch (Exception ex) {
                onFailed("Không thể kết nối: " + ex.getMessage());
                return;
            }

            if (result == null) {
                onFailed("Không nhận được phản hồi từ socketHandler");
                return;
            }

            if ("success".equalsIgnoreCase(result.trim())) {
                onSuccess();
                return;
            }

            // parse lỗi dạng: "failed;message"
            String msg = parseFailedMessage(result);
            onFailed(msg);
        }, "connect-server-thread");

        t.setDaemon(true);
        t.start();
    }

    private String parseFailedMessage(String result) {
        // an toàn: nếu không có ; thì lấy nguyên string
        int idx = result.indexOf(';');
        if (idx >= 0 && idx < result.length() - 1) {
            return result.substring(idx + 1).trim();
        }
        return result.trim();
    }

    private void onSuccess() {
        // Kết nối thành công, đang chờ bước bảo mật (AES key)
        // Việc chuyển scene sẽ do socketHandler xử lý khi nhận AESKEY từ server
        setLoading(true, "Đang bảo mật...");
    }

    private void onFailed(String failedMsg) {
        setLoading(false, null);
        showError("Lỗi kết nối", failedMsg == null || failedMsg.isBlank()
                ? "Kết nối thất bại"
                : failedMsg);
    }
    // ===================================================================

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        txIP = new javax.swing.JTextField();
        txPort = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        btnConnect = new javax.swing.JButton();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        pgbLoading = new javax.swing.JProgressBar();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Kết nối");

        txIP.setFont(new java.awt.Font("Consolas", 0, 18)); // NOI18N
        txIP.setText("127.0.0.1");

        txPort.setFont(new java.awt.Font("Consolas", 0, 18)); // NOI18N
        txPort.setText("5056");

        jLabel2.setFont(new java.awt.Font("Dialog", 1, 24)); // NOI18N
        jLabel2.setText("KẾT NỐI SERVER");

        btnConnect.setFont(new java.awt.Font("Dialog", 1, 18)); // NOI18N
        btnConnect.setText("Kết nối");
        btnConnect.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));

        jLabel3.setText("IP");

        jLabel4.setText("Port");

        pgbLoading.setIndeterminate(true);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addGroup(javax.swing.GroupLayout.Alignment.CENTER, layout.createSequentialGroup()
                                                .addGap(10, 10, 10)
                                                .addComponent(jLabel2))
                                        .addGroup(layout.createSequentialGroup()
                                                .addContainerGap()
                                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                        .addComponent(btnConnect, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addComponent(pgbLoading, javax.swing.GroupLayout.DEFAULT_SIZE, 292, Short.MAX_VALUE)
                                                        .addGroup(layout.createSequentialGroup()
                                                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                                        .addComponent(txIP, javax.swing.GroupLayout.PREFERRED_SIZE, 207, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                                        .addGroup(layout.createSequentialGroup()
                                                                                .addGap(92, 92, 92)
                                                                                .addComponent(jLabel3)))
                                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                                        .addComponent(txPort)
                                                                        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                                                                .addGap(0, 0, Short.MAX_VALUE)
                                                                                .addComponent(jLabel4)
                                                                                .addGap(29, 29, 29)))))))
                                .addContainerGap())
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jLabel2)
                                .addGap(18, 18, 18)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabel4)
                                        .addComponent(jLabel3))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(txIP, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txPort, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 24, Short.MAX_VALUE)
                                .addComponent(pgbLoading, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnConnect, javax.swing.GroupLayout.PREFERRED_SIZE, 56, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ex) {
            java.util.logging.Logger.getLogger(ConnectServer.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }

        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new ConnectServer().setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnConnect;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JProgressBar pgbLoading;
    private javax.swing.JTextField txIP;
    private javax.swing.JTextField txPort;
    // End of variables declaration//GEN-END:variables
}
