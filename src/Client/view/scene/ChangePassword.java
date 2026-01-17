/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package Client.view.scene;

import Client.RunClient;
import Client.view.helper.ResponsiveUI;
import Client.view.helper.Validation;

import java.awt.Cursor;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 *
 * @author Phat Dat < dat at 05.phatdat@gmail.com >
 */
public class ChangePassword extends javax.swing.JFrame {

    private volatile boolean loading = false;

    /**
     * Creates new form ChangePassword
     */
    public ChangePassword() {
        initComponents();

        // ===== QUAN TRỌNG: enable responsive NGAY SAU initComponents() =====
        ResponsiveUI.enable(this);

        // đặt cạnh profile nếu có, không có thì center
        if (RunClient.profileScene != null) {
            this.setLocationRelativeTo(RunClient.profileScene);
        } else {
            this.setLocationRelativeTo(null);
        }

        setTitle("Đổi mật khẩu");

        // default hidden
        pgbLoading.setVisible(false);

        // Enter ở ô cuối -> save
        txRepeatPassword.addActionListener(e -> doSave());

        // để đồng bộ hành vi (UI builder đã addActionListener cho nút rồi, nhưng mình set lại vẫn ok)
        btnSave.addActionListener(e -> doSave());
        btnCancel.addActionListener(e -> doCancel());
    }

    // ============================ UI HELPERS ============================
    public void setLoading(boolean isLoading) {
        loading = isLoading;

        SwingUtilities.invokeLater(() -> {
            pgbLoading.setVisible(isLoading);

            txOldPassword.setEnabled(!isLoading);
            txNewPassword.setEnabled(!isLoading);
            txRepeatPassword.setEnabled(!isLoading);

            btnCancel.setEnabled(!isLoading);
            btnSave.setEnabled(!isLoading);

            btnSave.setText(isLoading ? "Đang xử lý..." : "Lưu");

            setCursor(isLoading
                    ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR)
                    : Cursor.getDefaultCursor());
        });
    }

    private void showError(String title, String msg) {
        JOptionPane.showMessageDialog(this, msg, title, JOptionPane.ERROR_MESSAGE);
    }

    private void showInfo(String title, String msg) {
        JOptionPane.showMessageDialog(this, msg, title, JOptionPane.INFORMATION_MESSAGE);
    }

    private void resetForm() {
        txOldPassword.setText("");
        txNewPassword.setText("");
        txRepeatPassword.setText("");
        txOldPassword.requestFocusInWindow();
    }
    // ===================================================================

    // ============================ LOGIC ================================
    private void doSave() {
        if (loading) return;

        String oldPass = new String(txOldPassword.getPassword());
        String newPass = new String(txNewPassword.getPassword());
        String rePass = new String(txRepeatPassword.getPassword());

        // basic validate
        if (oldPass.isBlank()) {
            showError("Lỗi", "Vui lòng nhập mật khẩu cũ");
            txOldPassword.requestFocusInWindow();
            return;
        }

        // nếu bạn có Validation.checkPassword thì dùng cho đồng bộ với Login/Signup
        if (!Validation.checkPassword(newPass)) {
            showError("Lỗi", "Mật khẩu mới phải từ 6-30 ký tự");
            txNewPassword.requestFocusInWindow();
            return;
        }

        if (!newPass.equals(rePass)) {
            showError("Lỗi", "Mật khẩu nhập lại không khớp");
            txRepeatPassword.requestFocusInWindow();
            txRepeatPassword.selectAll();
            return;
        }

        // optional: tránh đặt mật khẩu mới trùng mật khẩu cũ
        if (oldPass.equals(newPass)) {
            showError("Lỗi", "Mật khẩu mới không được trùng mật khẩu cũ");
            txNewPassword.requestFocusInWindow();
            txNewPassword.selectAll();
            return;
        }

        // loading ON
        setLoading(true);

        // gọi socket handler (thường nó sẽ callback để tắt loading + đóng form)
        // => bạn nhớ: khi server trả về OK/FAIL thì gọi changePasswordScene.setLoading(false) hoặc dispose()
        RunClient.socketHandler.changePassword(oldPass, newPass);
    }

    private void doCancel() {
        if (loading) return;
        this.dispose();
    }

    /**
     * Gợi ý: socketHandler có thể gọi hàm này khi đổi pass thành công
     * (không bắt buộc, nhưng dùng sẽ "đẹp")
     */
    public void onChangePasswordSuccess(String msg) {
        setLoading(false);
        showInfo("Thành công", msg == null || msg.isBlank() ? "Đổi mật khẩu thành công" : msg);
        resetForm();
        this.dispose();
    }

    /**
     * Gợi ý: socketHandler có thể gọi hàm này khi đổi pass thất bại
     */
    public void onChangePasswordFailed(String msg) {
        setLoading(false);
        showError("Thất bại", msg == null || msg.isBlank() ? "Đổi mật khẩu thất bại" : msg);
        txOldPassword.requestFocusInWindow();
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

        jPanel8 = new javax.swing.JPanel();
        lbBirthday1 = new javax.swing.JLabel();
        txOldPassword = new javax.swing.JPasswordField();
        txNewPassword = new javax.swing.JPasswordField();
        lbBirthday2 = new javax.swing.JLabel();
        txRepeatPassword = new javax.swing.JPasswordField();
        lbBirthday3 = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        jLabel11 = new javax.swing.JLabel();
        pgbLoading = new javax.swing.JProgressBar();
        btnCancel = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Đổi mật khẩu");
        setLocationByPlatform(true);
        setResizable(true);

        lbBirthday1.setFont(new java.awt.Font("Tahoma", 0, 15)); // NOI18N
        lbBirthday1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/client/view/asset/icons8_forgot_password_48px.png"))); // NOI18N

        lbBirthday2.setFont(new java.awt.Font("Tahoma", 0, 15)); // NOI18N
        lbBirthday2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/client/view/asset/icons8_password_48px.png"))); // NOI18N

        lbBirthday3.setFont(new java.awt.Font("Tahoma", 0, 15)); // NOI18N
        lbBirthday3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/client/view/asset/icons8_forgot_password_48px.png"))); // NOI18N

        jLabel9.setText("Mật khẩu cũ");

        jLabel10.setText("Mật khẩu mới");

        jLabel11.setText("Nhập lại mật khẩu mới");

        pgbLoading.setIndeterminate(true);

        btnCancel.setIcon(new javax.swing.ImageIcon(getClass().getResource("/client/view/asset/icons8_cancel_24px.png"))); // NOI18N
        btnCancel.setText("Hủy");

        btnSave.setIcon(new javax.swing.ImageIcon(getClass().getResource("/client/view/asset/icons8_ok_24px.png"))); // NOI18N
        btnSave.setText("Lưu");

        javax.swing.GroupLayout jPanel8Layout = new javax.swing.GroupLayout(jPanel8);
        jPanel8.setLayout(jPanel8Layout);
        jPanel8Layout.setHorizontalGroup(
                jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel8Layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(pgbLoading, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addGroup(jPanel8Layout.createSequentialGroup()
                                                .addGroup(jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                        .addGroup(jPanel8Layout.createSequentialGroup()
                                                                .addComponent(lbBirthday1)
                                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                                .addGroup(jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                                        .addComponent(jLabel9)
                                                                        .addComponent(txOldPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 199, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                                        .addGroup(jPanel8Layout.createSequentialGroup()
                                                                .addComponent(lbBirthday2)
                                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                                .addGroup(jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                                        .addComponent(jLabel10)
                                                                        .addComponent(txNewPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 199, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                                        .addGroup(jPanel8Layout.createSequentialGroup()
                                                                .addComponent(lbBirthday3)
                                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                                .addGroup(jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                                        .addComponent(jLabel11)
                                                                        .addComponent(txRepeatPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 199, javax.swing.GroupLayout.PREFERRED_SIZE))))
                                                .addGap(0, 0, Short.MAX_VALUE)))
                                .addContainerGap())
                        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel8Layout.createSequentialGroup()
                                .addGap(0, 0, Short.MAX_VALUE)
                                .addComponent(btnCancel)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnSave))
        );
        jPanel8Layout.setVerticalGroup(
                jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel8Layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jLabel9)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                        .addComponent(lbBirthday1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(txOldPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel10)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                        .addComponent(lbBirthday2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(txNewPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel11)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                        .addComponent(lbBirthday3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(txRepeatPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 48, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(18, 18, 18)
                                .addComponent(pgbLoading, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(btnSave)
                                        .addComponent(btnCancel))
                                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jPanel8, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jPanel8, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents
    // End of variables declaration//GEN-BEGIN:variables
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnSave;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel8;
    private javax.swing.JLabel lbBirthday1;
    private javax.swing.JLabel lbBirthday2;
    private javax.swing.JLabel lbBirthday3;
    private javax.swing.JProgressBar pgbLoading;
    private javax.swing.JPasswordField txNewPassword;
    private javax.swing.JPasswordField txOldPassword;
    private javax.swing.JPasswordField txRepeatPassword;
    // End of variables declaration//GEN-END:variables
}
