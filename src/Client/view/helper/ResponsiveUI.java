package Client.view.helper;

import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferedImage;
import java.util.WeakHashMap;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;

/**
 * ResponsiveUI - Scale UI theo cửa sổ (font + icon + padding) mà không làm méo icon.
 * - Giữ nguyên layout manager (GroupLayout/BorderLayout/BoxLayout...)
 * - Icon scale theo tỉ lệ đồng nhất (uniform) -> không bị biến dạng
 * - Debounce resize bằng Swing Timer để mượt
 */
public final class ResponsiveUI {

    private static final String KEY_BASE_FONT = "rui.baseFont";
    private static final String KEY_BASE_ICON = "rui.baseIcon";
    private static final String KEY_BASE_BORDER = "rui.baseBorder";
    private static final String KEY_BASE_DIM = "rui.baseDim";
    private static final String KEY_DONE = "rui.done";

    // Tránh memory leak khi lưu state cho Window
    private static final WeakHashMap<Window, State> STATES = new WeakHashMap<>();

    private ResponsiveUI() {}

    public static void enable(Window window) {
        if (window == null) return;

        // tránh gắn 2 lần
        if (window instanceof RootPaneContainer rpc) {
            JRootPane root = rpc.getRootPane();
            if (root != null && Boolean.TRUE.equals(root.getClientProperty(KEY_DONE))) return;
            if (root != null) root.putClientProperty(KEY_DONE, Boolean.TRUE);
        }

        // đảm bảo chạy trên EDT
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> enable(window));
            return;
        }

        State st = new State();
        st.baseSize = window.getSize();
        if (st.baseSize.width <= 0 || st.baseSize.height <= 0) {
            // fallback nếu chưa pack()
            st.baseSize = new Dimension(900, 600);
        }

        // quét cây component để lưu "gốc" (font/icon/border) 1 lần
        Container root = (window instanceof RootPaneContainer rpc) ? rpc.getContentPane() : window;
        captureBaseTree(root);

        // Debounce: resize liên tục không lag
        st.debounce = new Timer(35, e -> applyScale(window));
        st.debounce.setRepeats(false);

        // gắn listener resize
        window.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                State s = STATES.get(window);
                if (s == null) return;
                s.debounce.restart();
            }
        });

        STATES.put(window, st);

        // scale lần đầu
        applyScale(window);
    }

    /** Cho phép chỉnh “độ nhỏ gọn” mà vẫn không quá nhỏ để nhìn */
    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static void applyScale(Window window) {
        if (window == null) return;
        State st = STATES.get(window);
        if (st == null) return;

        Dimension cur = window.getSize();
        Dimension base = st.baseSize;

        // scale đồng nhất để không méo (lấy theo cạnh nhỏ hơn)
        double sx = (double) cur.width / (double) base.width;
        double sy = (double) cur.height / (double) base.height;
        double scale = Math.min(sx, sy);

        // Clamp để cửa sổ "nhỏ gọn" nhưng không làm UI bé tí / quá to
        // Bạn có thể chỉnh min/max nếu muốn gọn hơn nữa.
        scale = clamp(scale, 0.85, 1.35);

        Container root = (window instanceof RootPaneContainer rpc) ? rpc.getContentPane() : window;
        scaleTree(root, scale);

        // revalidate + repaint để layout update
        root.invalidate();
        root.validate();
        root.repaint();
    }

    private static void captureBaseTree(Component c) {
        if (c == null) return;

        if (c instanceof JComponent jc) {
            // Lưu font gốc
            if (jc.getClientProperty(KEY_BASE_FONT) == null) {
                Font f = jc.getFont();
                if (f != null) jc.putClientProperty(KEY_BASE_FONT, f);
            }

            // Lưu border gốc
            if (jc.getClientProperty(KEY_BASE_BORDER) == null) {
                Border b = jc.getBorder();
                if (b != null) jc.putClientProperty(KEY_BASE_BORDER, b);
            }

            // Lưu icon gốc cho JLabel/JButton/JToggleButton...
            Icon ic = null;
            if (jc instanceof JLabel lbl) ic = lbl.getIcon();
            else if (jc instanceof AbstractButton ab) ic = ab.getIcon();

            if (ic instanceof ImageIcon && jc.getClientProperty(KEY_BASE_ICON) == null) {
                jc.putClientProperty(KEY_BASE_ICON, ic);
            }

            // Lưu preferred size gốc (nếu có set cứng)
            if (jc.getClientProperty(KEY_BASE_DIM) == null) {
                Dimension pref = jc.getPreferredSize();
                if (pref != null) jc.putClientProperty(KEY_BASE_DIM, new Dimension(pref));
            }
        }

        if (c instanceof Container ct) {
            for (Component child : ct.getComponents()) captureBaseTree(child);
        }
    }

    private static void scaleTree(Component c, double scale) {
        if (c == null) return;

        if (c instanceof JComponent jc) {
            // scale font
            Font baseFont = (Font) jc.getClientProperty(KEY_BASE_FONT);
            if (baseFont != null) {
                float newSize = (float) (baseFont.getSize2D() * scale);
                // tránh font quá nhỏ
                newSize = Math.max(newSize, 11f);
                jc.setFont(baseFont.deriveFont(newSize));
            }

            // scale icon (uniform, không méo)
            Icon baseIcon = (Icon) jc.getClientProperty(KEY_BASE_ICON);
            if (baseIcon instanceof ImageIcon iic) {
                Image img = iic.getImage();
                int bw = iic.getIconWidth();
                int bh = iic.getIconHeight();

                int nw = (int) Math.round(bw * scale);
                int nh = (int) Math.round(bh * scale);
                nw = Math.max(nw, 16);
                nh = Math.max(nh, 16);

                Image scaled = getHighQualityScaled(img, nw, nh);
                ImageIcon out = new ImageIcon(scaled);

                if (jc instanceof JLabel lbl) lbl.setIcon(out);
                else if (jc instanceof AbstractButton ab) ab.setIcon(out);
            }

            // scale border padding nếu là EmptyBorder hoặc TitledBorder
            Border baseBorder = (Border) jc.getClientProperty(KEY_BASE_BORDER);
            if (baseBorder != null) {
                jc.setBorder(scaleBorder(baseBorder, scale));
            }

            // (Tuỳ chọn) scale preferred size nếu bạn set cứng ở đâu đó
            // => nếu bạn không setPreferredSize nhiều thì đoạn này không cần cũng được.
            Dimension baseDim = (Dimension) jc.getClientProperty(KEY_BASE_DIM);
            if (baseDim != null && baseDim.width > 0 && baseDim.height > 0) {
                // Không ép mọi component (dễ phá GroupLayout), chỉ apply cho vài loại hay set cứng
                if (jc instanceof JButton || jc instanceof JTextField || jc instanceof JPasswordField || jc instanceof JComboBox) {
                    int pw = (int) Math.round(baseDim.width * scale);
                    int ph = (int) Math.round(baseDim.height * scale);
                    jc.setPreferredSize(new Dimension(Math.max(pw, 60), Math.max(ph, 26)));
                }
            }
        }

        if (c instanceof Container ct) {
            for (Component child : ct.getComponents()) scaleTree(child, scale);
        }
    }

    private static Border scaleBorder(Border b, double scale) {
        if (b instanceof EmptyBorder eb) {
            Insets in = eb.getBorderInsets();
            return new EmptyBorder(
                    (int) Math.round(in.top * scale),
                    (int) Math.round(in.left * scale),
                    (int) Math.round(in.bottom * scale),
                    (int) Math.round(in.right * scale)
            );
        }
        if (b instanceof TitledBorder tb) {
            Border inner = tb.getBorder();
            Border scaledInner = (inner != null) ? scaleBorder(inner, scale) : null;
            TitledBorder out = new TitledBorder(
                    scaledInner,
                    tb.getTitle(),
                    tb.getTitleJustification(),
                    tb.getTitlePosition()
            );
            out.setTitleFont(tb.getTitleFont()); // font sẽ được scale ở component
            out.setTitleColor(tb.getTitleColor());
            return out;
        }
        return b; // các border khác để nguyên
    }

    private static Image getHighQualityScaled(Image src, int w, int h) {
        if (src == null) return null;

        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = dst.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawImage(src, 0, 0, w, h, null);
        g2.dispose();
        return dst;
    }

    private static final class State {
        Dimension baseSize;
        Timer debounce;
    }
}
