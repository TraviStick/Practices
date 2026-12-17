import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.YearMonth;
import java.util.*;
import java.util.List;

/**
 * GameMarket - game items & accounts marketplace prototype (Java Swing, no libraries).
 * Features: login/register, browse + filter + sort, favourites, post listings (drag & drop images),
 * image gallery, price chart, checkout (simulated), orders, and buyer/seller chat.
 * Everything is in-memory: a real backend must replace Store (and hash passwords with bcrypt/argon2).
 */
public class MarketplaceApp extends JFrame {

    // ===================== THEME =====================
    static final String FONT = pickFont();
    static final Color BG = new Color(0xF4F3FB), PRIMARY = new Color(0x6C4DF6), PRIMARY_D = new Color(0x5336D8),
            PRIMARY_L = new Color(0xEFEBFF), ACCENT = new Color(0xFF6B9A), TEXT = new Color(0x1B1B2F),
            MUTED = new Color(0x717491), UP = new Color(0x1E9E5A), DOWN = new Color(0xD64545), BORDER = new Color(0xE4E2F2);

    static String pickFont() {
        Set<String> have = new HashSet<>(Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String s : new String[]{"Segoe UI", "Inter", "SF Pro Text", "Helvetica Neue", "Ubuntu", "Noto Sans", "DejaVu Sans"})
            if (have.contains(s)) return s;
        return Font.SANS_SERIF;
    }
    static Font f(int style, int size) { return new Font(FONT, style, size); }
    static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
    static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }
    static Color shade(Color c, int d) {
        return new Color(Math.max(0, Math.min(255, c.getRed() + d)), Math.max(0, Math.min(255, c.getGreen() + d)), Math.max(0, Math.min(255, c.getBlue() + d)), c.getAlpha());
    }
    static JLabel label(String t, int style, int size, Color c) {
        JLabel l = new JLabel(t); l.setFont(f(style, size)); l.setForeground(c); return l;
    }
    static String money(double v) { return String.format(Locale.US, "$%,.2f", v); }
    static String trunc(String s, int n) { return s.length() <= n ? s : s.substring(0, n - 3) + "..."; }
    static String ago(long t) {
        long s = (System.currentTimeMillis() - t) / 1000;
        if (s < 60) return "just now";
        if (s < 3600) return s / 60 + "m ago";
        if (s < 86400) return s / 3600 + "h ago";
        return s / 86400 + "d ago";
    }
    static JPanel flow(int align, int hgap, int vgap, Component... cs) {
        JPanel p = new JPanel(new FlowLayout(align, hgap, vgap)); p.setOpaque(false);
        for (Component c : cs) p.add(c);
        return p;
    }

    // ===================== REUSABLE WIDGETS =====================
    /** Rounded card with optional soft shadow and hover outline. */
    static class Round extends JPanel {
        Color fill, line = BORDER; final int arc; final boolean shadow; boolean hover;
        Round(LayoutManager lm, Color fill, int arc, boolean shadow, int inner) {
            super(lm); this.fill = fill; this.arc = arc; this.shadow = shadow; setOpaque(false);
            int p = shadow ? 6 : 0; setBorder(new EmptyBorder(p + inner, p + inner, p + inner, p + inner));
        }
        void setHover(boolean h) { if (hover != h) { hover = h; repaint(); } }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            int p = shadow ? 6 : 0, w = getWidth() - 2 * p, h = getHeight() - 2 * p;
            if (shadow) for (int i = 0; i < 6; i++) {
                g.setColor(new Color(70, 50, 160, hover ? 10 : 5));
                g.fillRoundRect(p - i, p - i + 2, w + 2 * i, h + 2 * i, arc + i * 2, arc + i * 2);
            }
            g.setColor(fill); g.fillRoundRect(p, p, w, h, arc, arc);
            g.setColor(hover ? alpha(PRIMARY, 150) : line); g.drawRoundRect(p, p, w - 1, h - 1, arc, arc);
            g.dispose(); super.paintComponent(g0);
        }
    }

    /** Diagonal gradient panel with soft decorative circles. */
    static class Grad extends JPanel {
        final Color a, b;
        Grad(Color a, Color b) { this.a = a; this.b = b; }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            g.setPaint(new GradientPaint(0, 0, a, getWidth(), getHeight(), b)); g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(new Color(255, 255, 255, 22));
            g.fillOval(getWidth() - 240, -90, 340, 340); g.fillOval(getWidth() - 420, getHeight() - 100, 230, 230);
            g.fillOval(-60, getHeight() - 70, 160, 160);
            g.dispose();
        }
    }

    enum Kind { PRIMARY, SOFT, GHOST, DANGER }

    static class Btn extends JButton {
        final Kind kind;
        Btn(String text, Kind kind) {
            super(text); this.kind = kind;
            setFont(f(Font.BOLD, 13)); setFocusPainted(false); setBorderPainted(false);
            setContentAreaFilled(false); setOpaque(false); setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 18, 10, 18));
        }
        Btn(String text, boolean primary) { this(text, primary ? Kind.PRIMARY : Kind.SOFT); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            boolean en = isEnabled(), hv = en && getModel().isRollover(), pr = en && getModel().isPressed();
            Color bg, fg;
            switch (kind) {
                case PRIMARY -> { bg = PRIMARY; fg = Color.WHITE; }
                case DANGER -> { bg = new Color(0xFDECEC); fg = DOWN; }
                case GHOST -> { bg = new Color(0, 0, 0, 0); fg = PRIMARY; }
                default -> { bg = PRIMARY_L; fg = PRIMARY; }
            }
            if (!en) { bg = kind == Kind.GHOST ? new Color(0, 0, 0, 0) : new Color(0xE6E5EE); fg = new Color(0x9A9CB0); }
            else if (hv || pr) bg = kind == Kind.GHOST ? PRIMARY_L : kind == Kind.PRIMARY ? (pr ? shade(PRIMARY_D, -15) : PRIMARY_D) : shade(bg, pr ? -22 : -10);
            g.setColor(bg); g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g.dispose(); setForeground(fg); super.paintComponent(g0);
        }
    }

    /** Pill toggle used for game filters. */
    static class Chip extends JToggleButton {
        Chip(String t) {
            super(t); setFont(f(Font.BOLD, 12)); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setOpaque(false); setBorder(new EmptyBorder(8, 16, 8, 16)); setCursor(new Cursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            boolean on = isSelected(), hv = getModel().isRollover();
            g.setColor(on ? PRIMARY : hv ? PRIMARY_L : Color.WHITE); g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            if (!on) { g.setColor(BORDER); g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight()); }
            g.dispose(); setForeground(on ? Color.WHITE : TEXT); super.paintComponent(g0);
        }
    }

    static class Pill extends JLabel {
        final Color bg;
        Pill(String t, Color bg, Color fg) {
            super(t); this.bg = bg; setForeground(fg); setFont(f(Font.BOLD, 11)); setBorder(new EmptyBorder(4, 10, 4, 10)); setOpaque(false);
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g); g.setColor(bg);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight()); g.dispose(); super.paintComponent(g0);
        }
    }

    static void paintFieldBg(Graphics2D g, JComponent c, int arc) {
        aa(g); g.setColor(Color.WHITE); g.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), arc, arc);
    }

    static class Field extends JTextField {
        final String hint;
        Field(String hint, int cols) {
            super(cols); this.hint = hint; setOpaque(false); setFont(f(Font.PLAIN, 14)); setForeground(TEXT); setCaretColor(PRIMARY);
            setFocusBorder(false);
            addFocusListener(new FocusAdapter() {
                public void focusGained(FocusEvent e) { setFocusBorder(true); repaint(); }
                public void focusLost(FocusEvent e) { setFocusBorder(false); repaint(); }
            });
        }
        void setFocusBorder(boolean on) { setBorder(new CompoundBorder(new LineBorder(on ? PRIMARY : BORDER, 1, true), new EmptyBorder(9, 12, 9, 12))); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); paintFieldBg(g, this, 12); g.dispose();
            super.paintComponent(g0);
            if (hint != null && getText().isEmpty() && !isFocusOwner()) {
                Graphics2D h = (Graphics2D) g0.create(); aa(h); h.setColor(new Color(0xA2A4B8)); h.setFont(getFont());
                Insets in = getInsets(); h.drawString(hint, in.left, (getHeight() + h.getFontMetrics().getAscent() - h.getFontMetrics().getDescent()) / 2); h.dispose();
            }
        }
    }

    static class PassField extends JPasswordField {
        PassField(int cols) {
            super(cols); setOpaque(false); setFont(f(Font.PLAIN, 14)); setForeground(TEXT); setCaretColor(PRIMARY); setFocusBorder(false);
            addFocusListener(new FocusAdapter() {
                public void focusGained(FocusEvent e) { setFocusBorder(true); repaint(); }
                public void focusLost(FocusEvent e) { setFocusBorder(false); repaint(); }
            });
        }
        void setFocusBorder(boolean on) { setBorder(new CompoundBorder(new LineBorder(on ? PRIMARY : BORDER, 1, true), new EmptyBorder(9, 12, 9, 12))); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); paintFieldBg(g, this, 12); g.dispose(); super.paintComponent(g0);
        }
    }

    static String val(JTextField t) { return t instanceof JPasswordField p ? new String(p.getPassword()).trim() : t.getText().trim(); }

    static Icon avatar(String name, int s) {
        return new Icon() {
            public int getIconWidth() { return s; }
            public int getIconHeight() { return s; }
            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create(); aa(g);
                Color base = Color.getHSBColor((Math.abs(name.hashCode()) % 360) / 360f, 0.5f, 0.85f);
                g.setPaint(new GradientPaint(x, y, base, x + s, y + s, base.darker())); g.fillOval(x, y, s, s);
                g.setColor(Color.WHITE); g.setFont(f(Font.BOLD, s / 2));
                String t = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(); FontMetrics fm = g.getFontMetrics();
                g.drawString(t, x + (s - fm.stringWidth(t)) / 2, y + (s + fm.getAscent() - fm.getDescent()) / 2); g.dispose();
            }
        };
    }
    static Icon logo(int s) {
        return new Icon() {
            public int getIconWidth() { return s; }
            public int getIconHeight() { return s; }
            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create(); aa(g);
                g.setPaint(new GradientPaint(x, y, PRIMARY, x + s, y + s, ACCENT)); g.fillRoundRect(x, y, s, s, s / 3, s / 3);
                g.setColor(Color.WHITE); g.setFont(f(Font.BOLD, s * 6 / 10)); FontMetrics fm = g.getFontMetrics();
                g.drawString("G", x + (s - fm.stringWidth("G")) / 2, y + (s + fm.getAscent() - fm.getDescent()) / 2); g.dispose();
            }
        };
    }
    static Shape heart(double cx, double cy, double s) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(cx, cy + s * 0.9);
        p.curveTo(cx - s * 1.5, cy - s * 0.1, cx - s * 0.7, cy - s * 1.1, cx, cy - s * 0.35);
        p.curveTo(cx + s * 0.7, cy - s * 1.1, cx + s * 1.5, cy - s * 0.1, cx, cy + s * 0.9);
        p.closePath(); return p;
    }

    // ===================== IMAGES =====================
    static final Map<String, BufferedImage> IMG = new HashMap<>();
    static BufferedImage load(String path) {
        if (!IMG.containsKey(path)) { BufferedImage im = null; try { im = ImageIO.read(new File(path)); } catch (Exception ignored) {} IMG.put(path, im); }
        return IMG.get(path);
    }
    /** Paints listing image #idx (cover-cropped) or a coloured placeholder, clipped to a rounded rectangle. */
    static void paintArt(Graphics2D g0, Listing l, int idx, int x, int y, int w, int h, int arc) {
        Graphics2D g = (Graphics2D) g0.create(); aa(g);
        g.clip(new java.awt.geom.RoundRectangle2D.Double(x, y, w, h, arc, arc));
        BufferedImage src = idx < l.images().size() ? load(l.images().get(idx)) : null;
        if (src != null) {
            double s = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
            int dw = (int) (src.getWidth() * s), dh = (int) (src.getHeight() * s);
            g.drawImage(src, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, null);
        } else {
            Color c = Color.getHSBColor((Math.abs(l.game().hashCode()) % 360) / 360f, 0.45f, 0.88f);
            g.setPaint(new GradientPaint(x, y, c, x + w, y + h, c.darker())); g.fillRect(x, y, w, h);
            g.setColor(new Color(255, 255, 255, 40)); g.fillOval(x + w - h / 2, y - h / 4, h, h);
            g.setColor(new Color(255, 255, 255, 215)); g.setFont(f(Font.BOLD, Math.max(16, h / 2)));
            String s = l.game().substring(0, 1); FontMetrics fm = g.getFontMetrics();
            g.drawString(s, x + (w - fm.stringWidth(s)) / 2, y + (h + fm.getAscent() - fm.getDescent()) / 2);
        }
        g.dispose();
    }
    static BufferedImage thumb(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics(); aa(g);
        double s = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
        int dw = (int) (src.getWidth() * s), dh = (int) (src.getHeight() * s);
        g.drawImage(src, (w - dw) / 2, (h - dh) / 2, dw, dh, null); g.dispose(); return out;
    }

    // ===================== DATA MODEL (mock, in-memory) =====================
    record Listing(int id, String seller, String game, String type, String title,
                   String description, double price, List<String> images, long created) {
        String itemKey() { return game + " | " + title; }
    }
    record Message(String from, String text, long time) {}

    static class Store {
        static final List<String> GAMES = List.of("Valorant", "Genshin Impact", "Mobile Legends", "Roblox", "Dota 2");
        static final List<Listing> listings = new ArrayList<>();
        static final Map<String, double[]> history = new HashMap<>();
        static final Map<String, String> accounts = new HashMap<>(), display = new HashMap<>();
        static final Map<String, Set<Integer>> favs = new HashMap<>();
        static final Set<String> demoSellers = new HashSet<>();
        static final Set<Integer> sold = new HashSet<>();
        static final List<Order> orders = new ArrayList<>();
        static final Map<Convo, List<Message>> chats = new LinkedHashMap<>();
        static String currentUser; static int nextId = 1;

        record Order(int id, Listing listing, String buyer, String method, String detail, double paid, long time) {}
        /** A conversation ties one listing to one buyer; each account only sees its own chats. */
        record Convo(Listing listing, String buyer) {
            String seller() { return listing.seller(); }
            String other(String me) { return buyer.equals(me) ? seller() : buyer; }
        }

        static {
            long h = 3600_000L, now = System.currentTimeMillis();
            seed("kuya_miguel", "Valorant", "Item", "Vandal Prime Skin", "Mint condition, never used. Transfer via gift.", 45, now - 2 * h);
            seed("aria_sells", "Genshin Impact", "Account", "AR 58 - Many 5-star characters", "Primary email changeable. 12 five-star characters.", 180, now - 5 * h);
            seed("mlbb_pro", "Mobile Legends", "Account", "Epic account - 90 skins", "Includes 2 collector skins. Moonton-bound.", 120, now - 9 * h);
            seed("blox_trader", "Roblox", "Item", "Limited Dominus", "Rare limited item, trade-ready.", 75, now - 20 * h);
            seed("dota_vault", "Dota 2", "Item", "Arcana bundle", "Three arcanas, tradable.", 60, now - 30 * h);
            seed("radiant_ace", "Valorant", "Account", "Radiant rank account", "Peaked Radiant, 140 skins, full access.", 320, now - 50 * h);
            seed("aria_sells", "Genshin Impact", "Item", "Primogem top-up pack", "6480 genesis crystals via official top-up, safe delivery.", 85, now - 70 * h);
            seed("blox_trader", "Roblox", "Item", "Korblox Deathspeaker bundle", "Rare bundle, instant trade after payment.", 210, now - 90 * h);
            for (Listing l : listings) demoSellers.add(l.seller().toLowerCase());
            accounts.put("demo", hash("demo", "demo123")); display.put("demo", "demo");   // demo login: demo / demo123
        }
        static void seed(String s, String g, String t, String title, String d, double p, long created) {
            listings.add(0, new Listing(nextId++, s, g, t, title, d, p, List.of(), created));
        }
        static String hash(String salt, String pass) {
            try {
                byte[] d = java.security.MessageDigest.getInstance("SHA-256").digest((salt + ":" + pass).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder(); for (byte b : d) sb.append(String.format("%02x", b)); return sb.toString();
            } catch (Exception e) { throw new IllegalStateException(e); }
        }
        /** Returns an error message, or null on success. */
        static String login(String user, String pass) {
            String k = user.toLowerCase();
            if (!accounts.containsKey(k) || !accounts.get(k).equals(hash(k, pass))) return "Incorrect username or password.";
            currentUser = display.get(k); return null;
        }
        static String register(String user, String pass) {
            if (!user.matches("[A-Za-z0-9_.]{3,20}")) return "Username: 3-20 letters, numbers, _ or .";
            String k = user.toLowerCase();
            if (accounts.containsKey(k) || demoSellers.contains(k)) return "That username is already taken.";
            accounts.put(k, hash(k, pass)); display.put(k, user); currentUser = user; return null;
        }
        static List<Listing> search(String q, String game, String type, int sort, boolean favOnly) {
            String s = q.trim().toLowerCase(); List<Listing> out = new ArrayList<>();
            for (Listing l : listings) {
                if (sold.contains(l.id())) continue;
                if (!s.isEmpty() && !(l.title().toLowerCase().contains(s) || l.seller().toLowerCase().contains(s)
                        || l.description().toLowerCase().contains(s) || l.game().toLowerCase().contains(s))) continue;
                if (!game.equals("All games") && !l.game().equals(game)) continue;
                if (!type.equals("All types") && !l.type().equals(type)) continue;
                if (favOnly && !isFav(l)) continue;
                out.add(l);
            }
            if (sort == 1) out.sort(Comparator.<Listing>comparingDouble(Listing::price));
            else if (sort == 2) out.sort(Comparator.<Listing>comparingDouble(Listing::price).reversed());
            else out.sort(Comparator.<Listing>comparingLong(Listing::created).reversed());
            return out;
        }
        static Listing add(String seller, String game, String type, String title, String desc, double price, List<String> imgs) {
            Listing l = new Listing(nextId++, seller, game, type, title, desc, price, imgs, System.currentTimeMillis());
            listings.add(0, l); return l;
        }
        static boolean remove(Listing l) {
            if (!l.seller().equals(currentUser) || sold.contains(l.id())) return false;
            listings.remove(l); chats.keySet().removeIf(c -> c.listing().id() == l.id()); return true;
        }
        static boolean isFav(Listing l) { return currentUser != null && favs.getOrDefault(currentUser, Set.of()).contains(l.id()); }
        static void toggleFav(Listing l) {
            if (currentUser == null) return;
            Set<Integer> s = favs.computeIfAbsent(currentUser, k -> new HashSet<>());
            if (!s.remove(l.id())) s.add(l.id());
        }
        static boolean buy(Listing l, String method, String detail) {
            if (sold.contains(l.id()) || l.seller().equals(currentUser)) return false;
            sold.add(l.id()); orders.add(new Order(orders.size() + 1001, l, currentUser, method, detail, l.price(), System.currentTimeMillis())); return true;
        }
        static Convo startChat(Listing l) {
            if (l.seller().equals(currentUser)) return null;
            Convo c = new Convo(l, currentUser); chat(c); return c;
        }
        static List<Message> chat(Convo c) {
            return chats.computeIfAbsent(c, k -> new ArrayList<>(List.of(new Message(k.seller(), "Hi! Thanks for checking my listing. Ask me anything.", System.currentTimeMillis()))));
        }
        static void send(Convo c, String from, String text) { chat(c).add(new Message(from, text, System.currentTimeMillis())); }
        /** Chats this user may see: ones they started as buyer, or ones where a buyer has written to their listing. */
        static List<Convo> inbox(String user) {
            List<Convo> out = new ArrayList<>();
            for (Map.Entry<Convo, List<Message>> e : chats.entrySet()) {
                Convo c = e.getKey();
                boolean asBuyer = c.buyer().equals(user);
                boolean asSeller = c.seller().equals(user) && e.getValue().stream().anyMatch(m -> m.from().equals(c.buyer()));
                if (asBuyer || asSeller) out.add(c);
            }
            out.sort(Comparator.<Convo>comparingLong(c -> { List<Message> m = chats.get(c); return m.get(m.size() - 1).time(); }).reversed());
            return out;
        }
        /** Simulated 30-day price history (sample data only). */
        static double[] priceHistory(Listing l) {
            return history.computeIfAbsent(l.itemKey(), k -> {
                Random r = new Random(k.hashCode()); double[] d = new double[30]; d[0] = 50;
                for (int i = 1; i < 30; i++) d[i] = d[i - 1] * (1 + (r.nextDouble() - 0.45) * 0.09);
                double scale = l.price() / d[29]; for (int i = 0; i < 30; i++) d[i] *= scale;
                return d;
            });
        }
    }

    // ===================== WINDOW / NAVIGATION =====================
    final CardLayout layout = new CardLayout();
    final JPanel root = new JPanel(layout);
    HomePanel home; DetailPanel detail; PostPanel post; ChatPanel chatPanel;
    JLabel toastLbl; javax.swing.Timer toastTimer;

    MarketplaceApp() {
        super("GameMarket - Buy & Sell Game Items and Accounts");
        setDefaultCloseOperation(EXIT_ON_CLOSE); setSize(1240, 800); setMinimumSize(new Dimension(1000, 680)); setLocationRelativeTo(null);
        home = new HomePanel(); detail = new DetailPanel(); post = new PostPanel(); chatPanel = new ChatPanel();
        root.add(new AuthPanel(), "AUTH"); root.add(home, "HOME"); root.add(detail, "DETAIL"); root.add(post, "POST"); root.add(chatPanel, "CHAT");
        setContentPane(root); go("AUTH");
    }
    void go(String name) { layout.show(root, name); }
    void logout() { Store.currentUser = null; chatPanel.reset(); post.clear(); go("AUTH"); }

    void toast(String msg) {
        if (toastLbl == null) {
            toastLbl = new JLabel("", SwingConstants.CENTER) {
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create(); aa(g); g.setColor(TEXT);
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24); g.dispose(); super.paintComponent(g0);
                }
            };
            toastLbl.setOpaque(false); toastLbl.setForeground(Color.WHITE); toastLbl.setFont(f(Font.BOLD, 13));
            toastLbl.setBorder(new EmptyBorder(12, 24, 12, 24));
            getLayeredPane().add(toastLbl, JLayeredPane.POPUP_LAYER);
            toastTimer = new javax.swing.Timer(2400, e -> toastLbl.setVisible(false)); toastTimer.setRepeats(false);
        }
        toastLbl.setText(msg); Dimension d = toastLbl.getPreferredSize();
        toastLbl.setBounds((getLayeredPane().getWidth() - d.width) / 2, getLayeredPane().getHeight() - d.height - 48, d.width, d.height);
        toastLbl.setVisible(true); toastTimer.restart();
    }

    /** Scrollable panel that follows the viewport width. */
    static class VPanel extends JPanel implements Scrollable {
        VPanel(LayoutManager lm) { super(lm); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 20; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 160; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }
    static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c); sp.setBorder(null); sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.getViewport().setBackground(BG); return sp;
    }
    /** Vertical stack that keeps children at their preferred height. */
    static JPanel stack(int gap, JComponent... cs) {
        JPanel p = new JPanel(new GridBagLayout()); p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints(); c.gridx = 0; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.NORTH;
        for (int i = 0; i < cs.length; i++) { c.gridy = i; c.insets = new Insets(0, 0, gap, 0); p.add(cs[i], c); }
        c.gridy = cs.length; c.weighty = 1; c.fill = GridBagConstraints.BOTH; c.insets = new Insets(0, 0, 0, 0); p.add(new JLabel(), c);
        return p;
    }

    // ===================== AUTH PANEL =====================
    class AuthPanel extends JPanel {
        boolean registerMode = false;
        Field user = new Field("Your username", 20), email = new Field("you@example.com", 20);
        PassField pass = new PassField(20), confirm = new PassField(20);
        JLabel title = label("Welcome back", Font.BOLD, 26, TEXT), sub = label("Log in to buy, sell and chat.", Font.PLAIN, 13, MUTED),
                error = label(" ", Font.PLAIN, 12, DOWN);
        JLabel emailL = label("Email", Font.BOLD, 12, MUTED), confL = label("Confirm password", Font.BOLD, 12, MUTED);
        Btn submit = new Btn("Log in", true), toggle = new Btn("Create an account", Kind.GHOST);
        JCheckBox show = new JCheckBox("Show password");

        AuthPanel() {
            setLayout(new GridLayout(1, 2));
            Grad left = new Grad(new Color(0x4B35C8), new Color(0xB04BE0)); left.setLayout(new GridBagLayout());
            JPanel brand = new JPanel(); brand.setOpaque(false); brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
            JLabel lg = new JLabel(logo(56)); lg.setAlignmentX(LEFT_ALIGNMENT); brand.add(lg); brand.add(Box.createVerticalStrut(18));
            JLabel b1 = label("GameMarket", Font.BOLD, 40, Color.WHITE), b2 = label("The friendly place to trade game items and accounts.", Font.PLAIN, 16, new Color(255, 255, 255, 220));
            b1.setAlignmentX(LEFT_ALIGNMENT); b2.setAlignmentX(LEFT_ALIGNMENT); brand.add(b1); brand.add(Box.createVerticalStrut(8)); brand.add(b2); brand.add(Box.createVerticalStrut(28));
            for (String s : new String[]{"Browse and filter thousands of listings", "Track price trends before you buy", "Chat with sellers before you pay", "Save favourites for later"}) {
                JLabel l = label("+  " + s, Font.PLAIN, 14, Color.WHITE); l.setAlignmentX(LEFT_ALIGNMENT); brand.add(l); brand.add(Box.createVerticalStrut(10));
            }
            left.add(brand);

            JPanel right = new JPanel(new GridBagLayout()); right.setBackground(BG);
            Round card = new Round(null, Color.WHITE, 22, true, 28); card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS)); card.setPreferredSize(new Dimension(410, 600));
            for (Component c : new Component[]{title, Box.createVerticalStrut(4), sub, Box.createVerticalStrut(20),
                    label("Username", Font.BOLD, 12, MUTED), Box.createVerticalStrut(4), user, Box.createVerticalStrut(12),
                    emailL, Box.createVerticalStrut(4), email, Box.createVerticalStrut(12),
                    label("Password", Font.BOLD, 12, MUTED), Box.createVerticalStrut(4), pass, Box.createVerticalStrut(4), show, Box.createVerticalStrut(8),
                    confL, Box.createVerticalStrut(4), confirm, Box.createVerticalStrut(8), error, Box.createVerticalStrut(8)}) {
                if (c instanceof JComponent jc) jc.setAlignmentX(LEFT_ALIGNMENT); card.add(c);
            }
            show.setOpaque(false); show.setFont(f(Font.PLAIN, 12)); show.setForeground(MUTED); show.setFocusPainted(false);
            char echo = pass.getEchoChar();
            show.addActionListener(e -> { char ch = show.isSelected() ? (char) 0 : echo; pass.setEchoChar(ch); confirm.setEchoChar(ch); });
            submit.setAlignmentX(LEFT_ALIGNMENT); toggle.setAlignmentX(LEFT_ALIGNMENT);
            submit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44)); toggle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            card.add(submit); card.add(Box.createVerticalStrut(6)); card.add(toggle);
            JLabel hint = label("Demo account:  demo / demo123", Font.PLAIN, 11, MUTED); hint.setAlignmentX(LEFT_ALIGNMENT);
            card.add(Box.createVerticalStrut(6)); card.add(hint);
            right.add(card);
            add(left); add(right);
            submit.addActionListener(e -> submit()); pass.addActionListener(e -> submit()); confirm.addActionListener(e -> submit());
            toggle.addActionListener(e -> { registerMode = !registerMode; refreshMode(); });
            refreshMode();
        }
        void refreshMode() {
            for (JComponent c : new JComponent[]{email, emailL, confirm, confL}) c.setVisible(registerMode);
            title.setText(registerMode ? "Create your account" : "Welcome back");
            sub.setText(registerMode ? "Join GameMarket in a few seconds." : "Log in to buy, sell and chat.");
            submit.setText(registerMode ? "Sign up" : "Log in");
            toggle.setText(registerMode ? "I already have an account" : "Create an account"); error.setText(" ");
        }
        void submit() {
            String u = user.getText().trim(), p = new String(pass.getPassword());
            if (u.isEmpty() || p.isEmpty()) { error.setText("Enter your username and password."); return; }
            String err;
            if (registerMode) {
                if (!email.getText().trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) { error.setText("Enter a valid email."); return; }
                if (p.length() < 6) { error.setText("Password must be at least 6 characters."); return; }
                if (!p.equals(new String(confirm.getPassword()))) { error.setText("Passwords do not match."); return; }
                err = Store.register(u, p);
            } else err = Store.login(u, p);
            if (err != null) { error.setText(err); return; }
            user.setText(""); email.setText(""); pass.setText(""); confirm.setText(""); error.setText(" "); show.setSelected(false);
            pass.setEchoChar(new JPasswordField().getEchoChar()); confirm.setEchoChar(pass.getEchoChar());
            registerMode = false; refreshMode();
            chatPanel.reset(); home.onLogin(); go("HOME"); toast("Welcome, " + Store.currentUser + "!");
        }
    }

    // ===================== LISTING COVER (card image with badges + favourite) =====================
    class Cover extends JComponent {
        final Listing l; final Runnable open;
        Cover(Listing l, int h, Runnable open) {
            this.l = l; this.open = open; setPreferredSize(new Dimension(100, h)); setCursor(new Cursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    if (heartZone().contains(e.getPoint())) { Store.toggleFav(l); home.onFavChanged(); toast(Store.isFav(l) ? "Saved to favourites" : "Removed from favourites"); repaint(); }
                    else open.run();
                }
            });
        }
        Rectangle heartZone() { return new Rectangle(getWidth() - 44, 8, 36, 36); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            paintArt(g, l, 0, 0, 0, getWidth(), getHeight(), 14);
            g.setFont(f(Font.BOLD, 11)); String t = l.type().toUpperCase(); FontMetrics fm = g.getFontMetrics(); int tw = fm.stringWidth(t) + 20;
            g.setColor(new Color(255, 255, 255, 235)); g.fillRoundRect(10, 10, tw, 24, 24, 24);
            g.setColor(PRIMARY); g.drawString(t, 20, 10 + (24 + fm.getAscent() - fm.getDescent()) / 2);
            Rectangle hz = heartZone(); g.setColor(new Color(255, 255, 255, 235)); g.fillOval(hz.x, hz.y, hz.width, hz.height);
            Shape h = heart(hz.x + 18, hz.y + 17, 7.5);
            if (Store.isFav(l)) { g.setColor(ACCENT); g.fill(h); } else { g.setColor(MUTED); g.setStroke(new BasicStroke(1.6f)); g.draw(h); }
            g.dispose();
        }
    }

    // ===================== HOME PANEL =====================
    class HomePanel extends JPanel {
        Field search = new Field("Search items, accounts, sellers...", 30);
        JComboBox<String> type = new JComboBox<>(new String[]{"All types", "Item", "Account"}),
                sort = new JComboBox<>(new String[]{"Newest first", "Price: low to high", "Price: high to low"});
        final JPanel grid = new JPanel(), gridWrap = new JPanel(new BorderLayout());
        final JLabel who = label("", Font.BOLD, 13, TEXT), heroTitle = label("Find your next loadout", Font.BOLD, 30, Color.WHITE), count = label("", Font.BOLD, 13, MUTED);
        final List<Chip> chips = new ArrayList<>(); final Chip savedChip = new Chip("Saved only");
        String gameFilter = "All games"; List<Listing> shown = new ArrayList<>(); int cols = -1; final JScrollPane sp;

        HomePanel() {
            setLayout(new BorderLayout()); setBackground(BG); grid.setOpaque(false); gridWrap.setOpaque(false);
            JPanel nav = new JPanel(new BorderLayout()); nav.setBackground(Color.WHITE);
            nav.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, BORDER), new EmptyBorder(10, 24, 10, 24)));
            JLabel brand = label("  GameMarket", Font.BOLD, 20, TEXT); brand.setIcon(logo(34));
            Btn sell = new Btn("+ Sell item", true), out = new Btn("Log out", Kind.GHOST), msg = new Btn("Messages", false), ord = new Btn("My orders", false);
            sell.addActionListener(e -> go("POST")); out.addActionListener(e -> logout());
            msg.addActionListener(e -> { chatPanel.open(null); go("CHAT"); }); ord.addActionListener(e -> showOrders());
            who.setIconTextGap(8);
            nav.add(brand, BorderLayout.WEST); nav.add(flow(FlowLayout.RIGHT, 10, 0, msg, ord, sell, who, out), BorderLayout.EAST);
            add(nav, BorderLayout.NORTH);

            Grad hero = new Grad(new Color(0x5B3FE0), new Color(0xC04FD8)); hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
            hero.setBorder(new EmptyBorder(30, 40, 30, 40));
            JLabel hs = label("Buy and sell game items & accounts safely. Chat with sellers and check price trends first.", Font.PLAIN, 14, new Color(255, 255, 255, 225));
            heroTitle.setAlignmentX(LEFT_ALIGNMENT); hs.setAlignmentX(LEFT_ALIGNMENT);
            JPanel sr = flow(FlowLayout.LEFT, 0, 0, search); sr.setAlignmentX(LEFT_ALIGNMENT);
            search.setPreferredSize(new Dimension(560, 46)); search.setFont(f(Font.PLAIN, 15));
            hero.add(heroTitle); hero.add(Box.createVerticalStrut(6)); hero.add(hs); hero.add(Box.createVerticalStrut(18)); hero.add(sr);

            JPanel chipRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); chipRow.setOpaque(false); ButtonGroup bg = new ButtonGroup();
            List<String> games = new ArrayList<>(); games.add("All games"); games.addAll(Store.GAMES);
            for (String gm : games) {
                Chip c = new Chip(gm); chips.add(c); bg.add(c); chipRow.add(c);
                c.addActionListener(e -> { gameFilter = gm; refresh(); });
            }
            chips.get(0).setSelected(true);
            for (JComboBox<String> cb : List.of(type, sort)) { cb.setFont(f(Font.PLAIN, 13)); cb.setBackground(Color.WHITE); cb.setFocusable(false); }
            savedChip.addActionListener(e -> refresh());
            JPanel controls = new JPanel(new BorderLayout()); controls.setOpaque(false);
            controls.add(count, BorderLayout.WEST); controls.add(flow(FlowLayout.RIGHT, 8, 0, savedChip, type, sort), BorderLayout.EAST);
            JPanel filters = new JPanel(new BorderLayout(0, 12)); filters.setOpaque(false); filters.setBorder(new EmptyBorder(18, 34, 6, 34));
            filters.add(chipRow, BorderLayout.NORTH); filters.add(controls, BorderLayout.CENTER);

            JPanel head = new JPanel(new BorderLayout()); head.setOpaque(false); head.add(hero, BorderLayout.NORTH); head.add(filters, BorderLayout.CENTER);
            gridWrap.setBorder(new EmptyBorder(0, 28, 24, 28));
            VPanel content = new VPanel(new BorderLayout()); content.setBackground(BG);
            content.add(head, BorderLayout.NORTH); content.add(gridWrap, BorderLayout.CENTER);
            sp = scroll(content); add(sp, BorderLayout.CENTER);
            sp.getViewport().addComponentListener(new ComponentAdapter() {
                public void componentResized(ComponentEvent e) { if (Math.max(1, (sp.getViewport().getWidth() - 56) / 300) != cols) layoutGrid(); }
            });
            search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                public void insertUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
            });
            type.addActionListener(e -> refresh()); sort.addActionListener(e -> refresh());
            refresh();
        }
        void onLogin() {
            who.setText(Store.currentUser); who.setIcon(avatar(Store.currentUser, 30)); heroTitle.setText("Welcome back, " + Store.currentUser);
            resetFilters();
        }
        void resetFilters() {
            search.setText(""); type.setSelectedIndex(0); sort.setSelectedIndex(0); savedChip.setSelected(false);
            chips.get(0).setSelected(true); gameFilter = "All games"; refresh();
        }
        void onFavChanged() { if (savedChip.isSelected()) refresh(); }
        void refresh() {
            shown = Store.search(search.getText(), gameFilter, (String) type.getSelectedItem(), sort.getSelectedIndex(), savedChip.isSelected());
            layoutGrid();
        }
        void layoutGrid() {
            cols = Math.max(1, (sp == null ? 0 : sp.getViewport().getWidth() - 56) / 300);
            gridWrap.removeAll(); grid.removeAll();
            count.setText(shown.size() + (shown.size() == 1 ? " listing" : " listings"));
            if (shown.isEmpty()) gridWrap.add(emptyState(), BorderLayout.NORTH);
            else {
                grid.setLayout(new GridLayout(0, cols, 0, 0));
                for (Listing l : shown) grid.add(card(l));
                while (grid.getComponentCount() % cols != 0) { JPanel s = new JPanel(); s.setOpaque(false); grid.add(s); }
                gridWrap.add(grid, BorderLayout.NORTH);
            }
            gridWrap.revalidate(); gridWrap.repaint();
        }
        JComponent emptyState() {
            Round r = new Round(new GridBagLayout(), Color.WHITE, 18, false, 40);
            JPanel in = new JPanel(); in.setOpaque(false); in.setLayout(new BoxLayout(in, BoxLayout.Y_AXIS));
            JLabel a = label("No listings found", Font.BOLD, 18, TEXT), b = label("Try a different search or clear your filters.", Font.PLAIN, 13, MUTED);
            Btn clear = new Btn("Clear filters", true); clear.addActionListener(e -> resetFilters());
            for (JComponent c : new JComponent[]{a, b, clear}) { c.setAlignmentX(CENTER_ALIGNMENT); in.add(c); in.add(Box.createVerticalStrut(10)); }
            r.add(in); return r;
        }
        void open(Listing l) { detail.setListing(l); go("DETAIL"); }
        Round card(Listing l) {
            Round c = new Round(new BorderLayout(0, 10), Color.WHITE, 18, true, 10);
            Cover cv = new Cover(l, 170, () -> open(l)); c.add(cv, BorderLayout.NORTH);
            JPanel text = new JPanel(); text.setOpaque(false); text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            JLabel t = label(trunc(l.title(), 34), Font.BOLD, 14, TEXT), m = label(l.game() + "  -  " + ago(l.created()), Font.PLAIN, 12, MUTED);
            t.setAlignmentX(LEFT_ALIGNMENT); m.setAlignmentX(LEFT_ALIGNMENT); text.add(t); text.add(Box.createVerticalStrut(2)); text.add(m);
            JLabel seller = label(l.seller(), Font.PLAIN, 12, MUTED); seller.setIcon(avatar(l.seller(), 22)); seller.setIconTextGap(6);
            JPanel bottom = new JPanel(new BorderLayout()); bottom.setOpaque(false);
            bottom.add(label(money(l.price()), Font.BOLD, 18, PRIMARY), BorderLayout.WEST); bottom.add(seller, BorderLayout.EAST);
            JPanel info = new JPanel(new BorderLayout(0, 8)); info.setOpaque(false); info.add(text, BorderLayout.NORTH); info.add(bottom, BorderLayout.SOUTH);
            c.add(info, BorderLayout.CENTER); wire(c, c, () -> open(l)); return c;
        }
        void wire(Component comp, Round card, Runnable click) {
            MouseAdapter ma = new MouseAdapter() {
                public void mouseClicked(MouseEvent e) { if (!(e.getSource() instanceof Cover)) click.run(); }
                public void mouseEntered(MouseEvent e) { card.setHover(true); }
                public void mouseExited(MouseEvent e) {
                    Point p = SwingUtilities.convertPoint((Component) e.getSource(), e.getPoint(), card); card.setHover(card.contains(p));
                }
            };
            comp.addMouseListener(ma); if (!(comp instanceof Cover)) comp.setCursor(new Cursor(Cursor.HAND_CURSOR));
            if (comp instanceof Container ct) for (Component k : ct.getComponents()) wire(k, card, click);
        }
        void showOrders() {
            String me = Store.currentUser;
            String[] buyCols = {"Order #", "Item", "Seller", "Paid", "Payment", "When"}, sellCols = {"Order #", "Item", "Buyer", "Amount", "Payment", "When"};
            List<Object[]> bought = new ArrayList<>(), sales = new ArrayList<>();
            for (Store.Order o : Store.orders) {
                if (o.buyer().equals(me)) bought.add(new Object[]{"#" + o.id(), o.listing().title(), o.listing().seller(), money(o.paid()), o.detail(), ago(o.time())});
                if (o.listing().seller().equals(me)) sales.add(new Object[]{"#" + o.id(), o.listing().title(), o.buyer(), money(o.paid()), o.detail(), ago(o.time())});
            }
            JTabbedPane tabs = new JTabbedPane(); tabs.setFont(f(Font.BOLD, 13));
            tabs.addTab("My purchases (" + bought.size() + ")", orderTable(buyCols, bought, "You haven't bought anything yet."));
            tabs.addTab("My sales (" + sales.size() + ")", orderTable(sellCols, sales, "None of your listings have been bought yet."));
            tabs.setPreferredSize(new Dimension(720, 280));
            JOptionPane.showMessageDialog(this, tabs, "My orders", JOptionPane.PLAIN_MESSAGE);
        }
        JComponent orderTable(String[] cols, List<Object[]> rows, String empty) {
            if (rows.isEmpty()) { JLabel l = label(empty, Font.PLAIN, 13, MUTED); l.setHorizontalAlignment(SwingConstants.CENTER); return l; }
            JTable t = new JTable(new javax.swing.table.DefaultTableModel(rows.toArray(new Object[0][]), cols) {
                @Override public boolean isCellEditable(int r, int c) { return false; }
            });
            t.setFont(f(Font.PLAIN, 13)); t.setRowHeight(32); t.setShowGrid(false); t.setIntercellSpacing(new Dimension(0, 0));
            t.getTableHeader().setFont(f(Font.BOLD, 12)); t.setSelectionBackground(PRIMARY_L); t.setSelectionForeground(TEXT);
            return new JScrollPane(t);
        }
    }

    // ===================== DETAIL PANEL =====================
    class Gallery extends JPanel {
        Listing l; int idx;
        final JComponent main = new JComponent() {
            @Override protected void paintComponent(Graphics g) { if (l != null) paintArt((Graphics2D) g, l, idx, 0, 0, getWidth(), getHeight(), 20); }
        };
        final JPanel strip = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        Gallery() {
            super(new BorderLayout(0, 10)); setOpaque(false); strip.setOpaque(false);
            main.setPreferredSize(new Dimension(540, 350)); add(main, BorderLayout.CENTER); add(strip, BorderLayout.SOUTH);
        }
        void set(Listing nl) {
            l = nl; idx = 0; strip.removeAll(); int n = l.images().size();
            if (n > 1) for (int i = 0; i < n; i++) {
                final int ii = i;
                JComponent t = new JComponent() {
                    @Override protected void paintComponent(Graphics g0) {
                        Graphics2D g = (Graphics2D) g0; paintArt(g, l, ii, 0, 0, getWidth(), getHeight(), 12);
                        if (ii == idx) { aa(g); g.setColor(PRIMARY); g.setStroke(new BasicStroke(3f)); g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12); }
                    }
                };
                t.setPreferredSize(new Dimension(84, 60)); t.setCursor(new Cursor(Cursor.HAND_CURSOR));
                t.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { idx = ii; main.repaint(); strip.repaint(); } });
                strip.add(t);
            }
            revalidate(); repaint();
        }
    }

    class DetailPanel extends JPanel {
        Listing current; final Gallery gallery = new Gallery();
        final Pill gamePill = new Pill("", PRIMARY_L, PRIMARY), typePill = new Pill("", new Color(0xFFE8F0), new Color(0xD02F6A));
        final JLabel title = label("", Font.BOLD, 24, TEXT), price = label("", Font.BOLD, 34, PRIMARY), seller = label("", Font.BOLD, 14, TEXT),
                listed = label("", Font.PLAIN, 12, MUTED);
        final JTextArea desc = new JTextArea(); final PriceChart chart = new PriceChart();
        final Btn buyBtn = new Btn("Buy now", true), msgBtn = new Btn("Message seller", false), favBtn = new Btn("Save", Kind.GHOST), delBtn = new Btn("Remove listing", Kind.DANGER);

        DetailPanel() {
            setLayout(new BorderLayout()); setBackground(BG);
            Btn back = new Btn("<  Back to listings", false); back.addActionListener(e -> go("HOME"));
            JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 24, 14)); topBar.setBackground(Color.WHITE); topBar.setBorder(new MatteBorder(0, 0, 1, 0, BORDER)); topBar.add(back);
            add(topBar, BorderLayout.NORTH);

            Round info = new Round(null, Color.WHITE, 20, true, 18); info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS)); info.setPreferredSize(new Dimension(400, 430));
            seller.setIconTextGap(10);
            desc.setEditable(false); desc.setLineWrap(true); desc.setWrapStyleWord(true); desc.setFont(f(Font.PLAIN, 14)); desc.setForeground(TEXT); desc.setOpaque(false); desc.setBorder(null);
            buyBtn.addActionListener(e -> checkout()); buyBtn.setFont(f(Font.BOLD, 15));
            msgBtn.addActionListener(e -> { if (current == null) return; chatPanel.open(current); go("CHAT"); });
            favBtn.addActionListener(e -> { Store.toggleFav(current); updateFav(); home.onFavChanged(); toast(Store.isFav(current) ? "Saved to favourites" : "Removed from favourites"); });
            delBtn.addActionListener(e -> {
                if (JOptionPane.showConfirmDialog(this, "Remove this listing? This cannot be undone.", "Remove listing", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION && Store.remove(current)) {
                    home.refresh(); go("HOME"); toast("Listing removed");
                }
            });
            JPanel pills = flow(FlowLayout.LEFT, 6, 0, gamePill, typePill);
            JPanel sRow = flow(FlowLayout.LEFT, 0, 0, seller);
            JPanel b1 = flow(FlowLayout.LEFT, 8, 0, buyBtn, msgBtn), b2 = flow(FlowLayout.LEFT, 8, 0, favBtn, delBtn);
            Round safe = new Round(new BorderLayout(), PRIMARY_L, 12, false, 10); safe.line = PRIMARY_L;
            safe.add(label("<html><div style='width:320px'>Stay safe: keep chats in GameMarket and never share your own passwords or codes.</div></html>", Font.PLAIN, 12, PRIMARY_D));
            for (JComponent c : new JComponent[]{pills, title, price, listed, sRow, b1, b2, safe}) {
                c.setAlignmentX(LEFT_ALIGNMENT); info.add(c); info.add(Box.createVerticalStrut(10));
            }
            JPanel topRow = new JPanel(new BorderLayout(26, 0)); topRow.setOpaque(false);
            topRow.add(gallery, BorderLayout.WEST); topRow.add(info, BorderLayout.CENTER);

            Round descCard = new Round(new BorderLayout(0, 8), Color.WHITE, 18, true, 18);
            descCard.add(label("Description", Font.BOLD, 15, TEXT), BorderLayout.NORTH); descCard.add(desc, BorderLayout.CENTER);
            Round chartCard = new Round(new BorderLayout(), Color.WHITE, 18, true, 10); chartCard.add(chart);

            VPanel page = new VPanel(new BorderLayout()); page.setBackground(BG); page.setBorder(new EmptyBorder(18, 28, 28, 28));
            page.add(stack(16, topRow, descCard, chartCard), BorderLayout.CENTER);
            add(scroll(page), BorderLayout.CENTER);
        }
        void updateFav() { favBtn.setText(Store.isFav(current) ? "Saved" : "Save"); }
        void checkout() {
            if (current == null) return;
            if (Store.sold.contains(current.id())) { JOptionPane.showMessageDialog(this, "Sorry, this listing is no longer available."); return; }
            JComboBox<String> method = new JComboBox<>(new String[]{"GCash", "PayPal", "Credit / Debit card", "Bank transfer"}); method.setFont(f(Font.PLAIN, 13));
            JPanel p = new JPanel(new GridLayout(0, 1, 0, 6));
            p.add(label(current.title(), Font.BOLD, 15, TEXT));
            p.add(label(current.game() + "  -  " + current.type() + "  -  Seller: " + current.seller(), Font.PLAIN, 12, MUTED));
            p.add(label("Total: " + money(current.price()), Font.BOLD, 20, PRIMARY));
            p.add(label("Payment method", Font.BOLD, 12, MUTED)); p.add(method);
            p.add(label("Demo checkout: no real payment is made. The seller delivers in-game after payment.", Font.PLAIN, 11, MUTED));
            if (JOptionPane.showConfirmDialog(this, p, "Checkout", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
            String m = (String) method.getSelectedItem(), det = collectPayment(m);
            if (det == null) return;
            if (Store.buy(current, m, det)) {
                home.refresh(); go("HOME"); toast("Order placed! Message the seller to arrange delivery.");
            } else JOptionPane.showMessageDialog(this, "Sorry, this listing is no longer available.");
        }
        /** Payment step for the chosen method; returns a summary string, or null if cancelled. */
        String collectPayment(String m) {
            if (m.equals("GCash")) {
                // Backend should create a real payment request and wait for its webhook; this QR is a clearly-labelled demo.
                JPanel qp = new JPanel(new BorderLayout(0, 8));
                qp.add(label("Demo QR for " + money(current.price()) + " (no real payment)", Font.BOLD, 14, TEXT), BorderLayout.NORTH);
                String payload = "GAMEMARKET-DEMO|order-" + (Store.orders.size() + 1001) + "|" + String.format(Locale.US, "%.2f", current.price());
                JLabel qr = new JLabel(new ImageIcon(new QR(payload).toImage(7, 3))); qr.setHorizontalAlignment(SwingConstants.CENTER);
                qp.add(qr, BorderLayout.CENTER);
                qp.add(label("In the real app this shows the GCash code. Tap \"I've paid\" to finish the demo.", Font.PLAIN, 11, MUTED), BorderLayout.SOUTH);
                int r = JOptionPane.showOptionDialog(this, qp, "Pay with GCash", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, new Object[]{"I've paid", "Cancel"}, "I've paid");
                return r == 0 ? "GCash (QR)" : null;
            }
            if (m.equals("PayPal")) {
                String[] v = form("Pay with PayPal", new String[]{"PayPal email"}, a -> a[0].matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") ? null : "Enter a valid PayPal email.");
                return v == null ? null : "PayPal: " + v[0];
            }
            if (m.equals("Credit / Debit card")) {
                String[] v = form("Pay by card", new String[]{"Name on card", "Card number", "Expiry (MM/YY)", "CVV"}, a -> {
                    if (a[0].isEmpty()) return "Enter the name on the card.";
                    String num = a[1].replace(" ", "");
                    if (!num.matches("\\d{13,19}") || !luhn(num)) return "Enter a valid card number.";
                    if (!a[2].matches("(0[1-9]|1[0-2])/\\d{2}")) return "Expiry must look like 08/28.";
                    YearMonth exp = YearMonth.of(2000 + Integer.parseInt(a[2].substring(3)), Integer.parseInt(a[2].substring(0, 2)));
                    if (exp.isBefore(YearMonth.now())) return "This card has expired.";
                    if (!a[3].matches("\\d{3,4}")) return "Enter the 3 or 4 digit CVV.";
                    return null;
                });
                if (v == null) return null;
                String num = v[1].replace(" ", ""); return "Card ending " + num.substring(num.length() - 4);   // never keep the full number or CVV
            }
            String[] v = form("Bank transfer", new String[]{"Bank name", "Account holder name", "Account number"}, a -> {
                if (a[0].isEmpty() || a[1].isEmpty()) return "Enter the bank and the account holder name.";
                if (!a[2].replace(" ", "").matches("\\d{6,20}")) return "Enter a valid account number.";
                return null;
            });
            if (v == null) return null;
            String acct = v[2].replace(" ", ""); return v[0] + " (acct ending " + acct.substring(acct.length() - 4) + ")";
        }
        boolean luhn(String n) {
            int sum = 0; boolean alt = false;
            for (int i = n.length() - 1; i >= 0; i--) { int d = n.charAt(i) - '0'; if (alt) { d *= 2; if (d > 9) d -= 9; } sum += d; alt = !alt; }
            return sum % 10 == 0;
        }
        /** Re-shows a form until the validator passes; returns values, or null on cancel. */
        String[] form(String title, String[] labels, java.util.function.Function<String[], String> validate) {
            JTextField[] fields = new JTextField[labels.length];
            JLabel err = label(" ", Font.PLAIN, 12, DOWN);
            JPanel p = new JPanel(new GridLayout(0, 1, 0, 4));
            for (int i = 0; i < labels.length; i++) {
                fields[i] = labels[i].equals("CVV") ? new PassField(24) : new Field(null, 24);
                p.add(label(labels[i], Font.BOLD, 12, MUTED)); p.add(fields[i]);
            }
            p.add(err);
            while (true) {
                if (JOptionPane.showConfirmDialog(this, p, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return null;
                String[] v = new String[fields.length]; for (int i = 0; i < v.length; i++) v[i] = val(fields[i]);
                String problem = validate.apply(v);
                if (problem == null) return v;
                err.setText(problem);
            }
        }
        void setListing(Listing l) {
            current = l; boolean mine = l.seller().equals(Store.currentUser);
            buyBtn.setEnabled(!mine); msgBtn.setEnabled(!mine); buyBtn.setText(mine ? "This is your listing" : "Buy now");
            delBtn.setVisible(mine); favBtn.setVisible(!mine); updateFav();
            gallery.set(l); gamePill.setText(l.game()); typePill.setText(l.type());
            title.setText("<html><div style='width:350px'>" + l.title().replace("&", "&amp;").replace("<", "&lt;") + "</div></html>");
            price.setText(money(l.price())); listed.setText("Listed " + ago(l.created()));
            seller.setText("Sold by " + l.seller()); seller.setIcon(avatar(l.seller(), 34));
            desc.setText(l.description()); chart.setData(l.itemKey(), Store.priceHistory(l));
        }
    }

    static class PriceChart extends JPanel {
        double[] d = new double[0]; String key = ""; int hover = -1;
        PriceChart() {
            setPreferredSize(new Dimension(100, 300)); setOpaque(false);
            addMouseMotionListener(new MouseMotionAdapter() {
                public void mouseMoved(MouseEvent e) {
                    if (d.length < 2) return;
                    double t = (e.getX() - 64) / (double) (getWidth() - 64 - 24);
                    hover = (int) Math.round(Math.max(0, Math.min(1, t)) * (d.length - 1)); repaint();
                }
            });
            addMouseListener(new MouseAdapter() { public void mouseExited(MouseEvent e) { hover = -1; repaint(); } });
        }
        void setData(String key, double[] d) { this.key = key; this.d = d; hover = -1; repaint(); }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0); if (d.length < 2) return;
            Graphics2D g = (Graphics2D) g0; aa(g);
            int l = 64, r = getWidth() - 24, t = 64, b = getHeight() - 40, n = d.length;
            double lo = Arrays.stream(d).min().getAsDouble() * 0.97, hi = Arrays.stream(d).max().getAsDouble() * 1.03;
            double avg = Arrays.stream(d).average().getAsDouble(), change = (d[n - 1] - d[0]) / d[0] * 100; Color c = change >= 0 ? UP : DOWN;
            g.setFont(f(Font.BOLD, 15)); g.setColor(TEXT); g.drawString("30-day price trend", l, 26);
            g.setFont(f(Font.PLAIN, 12)); g.setColor(MUTED); g.drawString(key + "   (simulated sample data)", l, 46);
            g.setFont(f(Font.BOLD, 18)); g.setColor(c);
            String ch = String.format(Locale.US, "%s%.1f%%", change >= 0 ? "+" : "", change);
            g.drawString(ch, r - g.getFontMetrics().stringWidth(ch), 30);
            g.setFont(f(Font.PLAIN, 11)); g.setColor(MUTED);
            String st = "Low " + money(Arrays.stream(d).min().getAsDouble()) + "   High " + money(Arrays.stream(d).max().getAsDouble()) + "   Avg " + money(avg);
            g.drawString(st, r - g.getFontMetrics().stringWidth(st), 48);
            for (int k = 0; k <= 4; k++) {
                double v = lo + k * (hi - lo) / 4; int y = (int) (b - (v - lo) / (hi - lo) * (b - t));
                g.setColor(new Color(0xEEEDF6)); g.drawLine(l, y, r, y); g.setColor(MUTED); g.drawString(money(v), 6, y + 4);
            }
            g.drawString("30d ago", l, getHeight() - 14); g.drawString("Today", r - 30, getHeight() - 14);
            Polygon area = new Polygon(); int[] xs = new int[n], ys = new int[n];
            for (int i = 0; i < n; i++) { xs[i] = l + i * (r - l) / (n - 1); ys[i] = (int) (b - (d[i] - lo) / (hi - lo) * (b - t)); area.addPoint(xs[i], ys[i]); }
            area.addPoint(r, b); area.addPoint(l, b);
            g.setPaint(new GradientPaint(0, t, alpha(c, 70), 0, b, alpha(c, 0))); g.fillPolygon(area);
            g.setColor(c); g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 1; i < n; i++) g.drawLine(xs[i - 1], ys[i - 1], xs[i], ys[i]);
            g.fillOval(xs[n - 1] - 4, ys[n - 1] - 4, 8, 8);
            if (hover >= 0) {
                g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{4, 4}, 0));
                g.setColor(MUTED); g.drawLine(xs[hover], t, xs[hover], b); g.setStroke(new BasicStroke(1f));
                g.setColor(Color.WHITE); g.fillOval(xs[hover] - 6, ys[hover] - 6, 12, 12); g.setColor(c); g.fillOval(xs[hover] - 4, ys[hover] - 4, 8, 8);
                int ago = n - 1 - hover; String tip = (ago == 0 ? "Today" : ago + "d ago") + ": " + money(d[hover]);
                g.setFont(f(Font.BOLD, 12));
                int tw = g.getFontMetrics().stringWidth(tip) + 18, tx = Math.max(l, Math.min(xs[hover] + 8, r - tw));
                g.setColor(TEXT); g.fillRoundRect(tx, t - 8, tw, 26, 10, 10);
                g.setColor(Color.WHITE); g.drawString(tip, tx + 9, t + 10);
            }
        }
    }

    // ===================== MESSAGES PANEL =====================
    class ChatPanel extends JPanel {
        static final String[] REPLIES = {"Yes, it's still available!", "Sure, I can do that. When would you like to proceed?",
                "Thanks for your interest. Checkout in the app and I'll deliver right after.", "I can answer that, just give me a minute."};
        final DefaultListModel<Store.Convo> convs = new DefaultListModel<>();
        final JList<Store.Convo> list = new JList<>(convs);
        final JPanel msgs = new JPanel(); final JScrollPane msgScroll;
        final JLabel header = label("Select a conversation", Font.BOLD, 16, TEXT), sub = label(" ", Font.PLAIN, 12, MUTED);
        final Field input = new Field("Type a message...", 20); final Btn sendBtn = new Btn("Send", true);
        Store.Convo active;

        ChatPanel() {
            setLayout(new BorderLayout()); setBackground(BG);
            Btn back = new Btn("<  Back", false); back.addActionListener(e -> go("HOME"));
            JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 12)); top.setBackground(Color.WHITE);
            top.setBorder(new MatteBorder(0, 0, 1, 0, BORDER)); top.add(back); top.add(label("Messages", Font.BOLD, 20, TEXT));
            add(top, BorderLayout.NORTH);
            list.setCellRenderer((li, c, i, sel, foc) -> {
                String me = Store.currentUser, other = c.other(me); List<Message> ms = Store.chat(c); Message last = ms.get(ms.size() - 1);
                JPanel p = new JPanel(new BorderLayout(10, 0)); p.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(0xF0EFF7)), new EmptyBorder(10, 14, 10, 14)));
                p.setBackground(sel ? PRIMARY_L : Color.WHITE); p.add(new JLabel(avatar(other, 38)), BorderLayout.WEST);
                JPanel t = new JPanel(new GridLayout(2, 1)); t.setOpaque(false);
                t.add(label(trunc(c.listing().title(), 26), Font.BOLD, 13, TEXT));
                t.add(label(trunc((last.from().equals(me) ? "You: " : other + ": ") + last.text(), 30), Font.PLAIN, 12, MUTED));
                p.add(t); return p;
            });
            list.setFixedCellHeight(-1);
            list.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) { active = list.getSelectedValue(); load(); } });
            JScrollPane ls = new JScrollPane(list); ls.setPreferredSize(new Dimension(300, 0)); ls.setBorder(new MatteBorder(0, 0, 0, 1, BORDER));
            msgs.setLayout(new BoxLayout(msgs, BoxLayout.Y_AXIS)); msgs.setBackground(BG); msgs.setBorder(new EmptyBorder(14, 18, 14, 18));
            JPanel msgWrap = new JPanel(new BorderLayout()); msgWrap.setBackground(BG); msgWrap.add(msgs, BorderLayout.NORTH);
            msgScroll = new JScrollPane(msgWrap); msgScroll.setBorder(null); msgScroll.getVerticalScrollBar().setUnitIncrement(16);
            JPanel bar = new JPanel(new BorderLayout(10, 0)); bar.setBackground(Color.WHITE); bar.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, BORDER), new EmptyBorder(12, 16, 12, 16)));
            bar.add(input, BorderLayout.CENTER); bar.add(sendBtn, BorderLayout.EAST);
            sendBtn.addActionListener(e -> send()); input.addActionListener(e -> send());
            JPanel hw = new JPanel(new GridLayout(2, 1)); hw.setBackground(Color.WHITE); hw.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, BORDER), new EmptyBorder(10, 18, 10, 18)));
            hw.add(header); hw.add(sub);
            JPanel right = new JPanel(new BorderLayout()); right.setBackground(BG);
            right.add(hw, BorderLayout.NORTH); right.add(msgScroll, BorderLayout.CENTER); right.add(bar, BorderLayout.SOUTH);
            add(ls, BorderLayout.WEST); add(right, BorderLayout.CENTER);
            load();
        }
        void refreshList() { convs.clear(); if (Store.currentUser != null) Store.inbox(Store.currentUser).forEach(convs::addElement); }
        /** Open the inbox; pass a listing to start a chat with its seller, or null to just show the inbox. */
        void open(Listing l) {
            active = null;
            Store.Convo target = l == null ? null : Store.startChat(l);
            refreshList();
            if (target != null) list.setSelectedValue(target, true);
            else if (!convs.isEmpty()) list.setSelectedIndex(0);
            else load();
        }
        /** Clear chats on login/logout so accounts never see each other's conversations. */
        void reset() { active = null; convs.clear(); load(); }
        void load() {
            msgs.removeAll();
            boolean on = active != null; input.setEnabled(on); sendBtn.setEnabled(on);
            if (on) {
                String other = active.other(Store.currentUser);
                header.setText(active.listing().title()); sub.setText("with " + other + (Store.demoSellers.contains(other.toLowerCase()) ? "  (demo seller - replies automatically)" : ""));
                for (Message m : Store.chat(active)) msgs.add(bubble(m));
            } else {
                header.setText("Select a conversation");
                sub.setText(convs.isEmpty() ? "No conversations yet. Open a listing and tap \"Message seller\"." : " ");
            }
            msgs.revalidate(); msgs.repaint();
            SwingUtilities.invokeLater(() -> { JScrollBar sb = msgScroll.getVerticalScrollBar(); sb.setValue(sb.getMaximum()); });
        }
        JComponent bubble(Message m) {
            boolean mine = m.from().equals(Store.currentUser);
            Font font = f(Font.PLAIN, 13); FontMetrics fm = getFontMetrics(font);
            int w = Math.min(340, fm.stringWidth(m.text()) + 10);
            JTextArea ta = new JTextArea(m.text()); ta.setFont(font); ta.setLineWrap(true); ta.setWrapStyleWord(true); ta.setEditable(false);
            ta.setOpaque(false); ta.setBorder(null); ta.setForeground(mine ? Color.WHITE : TEXT);
            ta.setSize(w, Short.MAX_VALUE); ta.setPreferredSize(new Dimension(w, ta.getPreferredSize().height));
            JLabel time = label(ago(m.time()), Font.PLAIN, 10, mine ? new Color(255, 255, 255, 180) : MUTED); time.setHorizontalAlignment(SwingConstants.RIGHT);
            Round b = new Round(new BorderLayout(0, 2), mine ? PRIMARY : Color.WHITE, 18, false, 10); b.line = mine ? PRIMARY : BORDER;
            b.add(ta, BorderLayout.CENTER); b.add(time, BorderLayout.SOUTH);
            JPanel row = new JPanel(new FlowLayout(mine ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 4)); row.setOpaque(false); row.add(b);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height)); return row;
        }
        void send() {
            String t = input.getText().trim(); if (t.isEmpty() || active == null) return;
            if (t.length() > 500) t = t.substring(0, 500);
            // Backend: POST /messages. Demo sellers (not real accounts) auto-reply so the prototype feels alive.
            Store.send(active, Store.currentUser, t); input.setText(""); load();
            Store.Convo c = active;
            if (Store.demoSellers.contains(c.seller().toLowerCase()) && c.buyer().equals(Store.currentUser)) {
                javax.swing.Timer tm = new javax.swing.Timer(1100, e -> {
                    Store.send(c, c.seller(), REPLIES[new Random().nextInt(REPLIES.length)]);
                    if (active == c) load();
                    list.repaint();
                });
                tm.setRepeats(false); tm.start();
            }
            list.repaint();
        }
    }

    // ===================== POST LISTING PANEL =====================
    class PostPanel extends JPanel {
        static final int MAX_IMAGES = 6;
        JComboBox<String> game = new JComboBox<>(Store.GAMES.toArray(new String[0])), type = new JComboBox<>(new String[]{"Item", "Account"});
        Field title = new Field("e.g. Vandal Prime skin", 20), price = new Field("0.00", 20);
        JTextArea desc = new JTextArea(6, 20);
        DefaultListModel<File> files = new DefaultListModel<>(); JList<File> list = new JList<>(files);
        Map<File, ImageIcon> icons = new HashMap<>(); JLabel error = label(" ", Font.BOLD, 12, DOWN);

        PostPanel() {
            setLayout(new BorderLayout()); setBackground(BG);
            Btn back = new Btn("<  Back", false); back.addActionListener(e -> go("HOME"));
            JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 12)); topBar.setBackground(Color.WHITE); topBar.setBorder(new MatteBorder(0, 0, 1, 0, BORDER));
            topBar.add(back); topBar.add(label("Create a listing", Font.BOLD, 20, TEXT)); add(topBar, BorderLayout.NORTH);

            Round card = new Round(new GridLayout(1, 2, 28, 0), Color.WHITE, 20, true, 26);
            desc.setLineWrap(true); desc.setWrapStyleWord(true); desc.setFont(f(Font.PLAIN, 14)); desc.setForeground(TEXT);
            desc.setBorder(new EmptyBorder(8, 10, 8, 10));
            JScrollPane dsp = new JScrollPane(desc); dsp.setBorder(new LineBorder(BORDER, 1, true));
            for (JComboBox<String> cb : List.of(game, type)) { cb.setFont(f(Font.PLAIN, 13)); cb.setBackground(Color.WHITE); cb.setFocusable(false); }
            JPanel left = new JPanel(); left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS)); left.setOpaque(false);
            JPanel row = new JPanel(new GridLayout(1, 2, 10, 0)); row.setOpaque(false); row.add(game); row.add(type);
            for (Component c : new Component[]{label("Game / Type", Font.BOLD, 12, MUTED), Box.createVerticalStrut(4), row, Box.createVerticalStrut(14),
                    label("Title", Font.BOLD, 12, MUTED), Box.createVerticalStrut(4), title, Box.createVerticalStrut(14),
                    label("Price (USD)", Font.BOLD, 12, MUTED), Box.createVerticalStrut(4), price, Box.createVerticalStrut(14),
                    label("Description (required)", Font.BOLD, 12, MUTED), Box.createVerticalStrut(4), dsp}) {
                if (c instanceof JComponent jc) jc.setAlignmentX(LEFT_ALIGNMENT); left.add(c);
            }
            JPanel right = new JPanel(new BorderLayout(0, 10)); right.setOpaque(false);
            JPanel head = new JPanel(new BorderLayout()); head.setOpaque(false);
            Btn add = new Btn("Add images", false), rem = new Btn("Remove", Kind.DANGER);
            head.add(label("Photos (1-" + MAX_IMAGES + ", first is the cover)", Font.BOLD, 13, TEXT), BorderLayout.WEST); head.add(flow(FlowLayout.RIGHT, 6, 0, add, rem), BorderLayout.EAST);
            list.setCellRenderer((li, file, i, sel, foc) -> {
                JLabel lb = new JLabel("<html><b>" + file.getName().replace("&", "&amp;").replace("<", "&lt;") + "</b><br><span style='color:#717491'>" + (i == 0 ? "Cover photo" : "Photo " + (i + 1)) + "</span></html>", icons.get(file), SwingConstants.LEFT);
                lb.setOpaque(true); lb.setFont(f(Font.PLAIN, 12)); lb.setIconTextGap(12); lb.setBorder(new EmptyBorder(6, 8, 6, 8)); lb.setBackground(sel ? PRIMARY_L : Color.WHITE); return lb;
            });
            list.setFixedCellHeight(72);
            list.setTransferHandler(new TransferHandler() {
                public boolean canImport(TransferSupport s) { return s.isDataFlavorSupported(java.awt.datatransfer.DataFlavor.javaFileListFlavor); }
                @SuppressWarnings("unchecked")
                public boolean importData(TransferSupport s) {
                    if (!canImport(s)) return false;
                    try { addImages((List<File>) s.getTransferable().getTransferData(java.awt.datatransfer.DataFlavor.javaFileListFlavor)); return true; }
                    catch (Exception e) { return false; }
                }
            });
            JScrollPane lsp = new JScrollPane(list); lsp.setBorder(new LineBorder(BORDER, 1, true));
            JLabel tip = label("Tip: drag and drop images here. Clear photos and honest descriptions sell faster.", Font.PLAIN, 12, MUTED);
            right.add(head, BorderLayout.NORTH); right.add(lsp, BorderLayout.CENTER); right.add(tip, BorderLayout.SOUTH);
            card.add(left); card.add(right);

            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8)); bottom.setOpaque(false);
            Btn cancel = new Btn("Cancel", false), publish = new Btn("Publish listing", true);
            bottom.add(error); bottom.add(cancel); bottom.add(publish);
            JPanel wrap = new JPanel(new BorderLayout()); wrap.setOpaque(false); wrap.setBorder(new EmptyBorder(20, 50, 20, 50));
            wrap.add(card, BorderLayout.CENTER); wrap.add(bottom, BorderLayout.SOUTH); add(wrap, BorderLayout.CENTER);

            add.addActionListener(e -> chooseImages()); rem.addActionListener(e -> list.getSelectedValuesList().forEach(files::removeElement));
            cancel.addActionListener(e -> go("HOME")); publish.addActionListener(e -> publish());
        }
        void chooseImages() {
            JFileChooser fc = new JFileChooser(); fc.setMultiSelectionEnabled(true);
            fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Images", "png", "jpg", "jpeg", "gif"));
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) addImages(Arrays.asList(fc.getSelectedFiles()));
        }
        void addImages(Collection<File> fs) {
            for (File file : fs) {
                if (files.contains(file)) continue;
                if (files.size() >= MAX_IMAGES) { error.setText("You can add up to " + MAX_IMAGES + " images."); break; }
                if (file.length() > 8L * 1024 * 1024) { error.setText(file.getName() + " is larger than 8 MB."); continue; }
                try {
                    BufferedImage im = ImageIO.read(file);
                    if (im == null) { error.setText(file.getName() + " is not a valid image."); continue; }
                    icons.put(file, new ImageIcon(thumb(im, 84, 60))); files.addElement(file); error.setText(" ");
                } catch (Exception ex) { error.setText("Could not read " + file.getName() + "."); }
            }
        }
        void clear() { title.setText(""); price.setText(""); desc.setText(""); files.clear(); icons.clear(); error.setText(" "); }
        void publish() {
            double p;
            try { p = Double.parseDouble(price.getText().trim().replace(",", "")); } catch (Exception e) { p = -1; }
            String t = title.getText().trim();
            if (t.isEmpty()) { error.setText("Enter a title."); return; }
            if (t.length() > 60) { error.setText("Title must be 60 characters or fewer."); return; }
            if (!Double.isFinite(p) || p <= 0 || p > 100000) { error.setText("Enter a price between 0.01 and 100,000."); return; }
            if (desc.getText().isBlank()) { error.setText("A description is required."); return; }
            if (desc.getText().length() > 1000) { error.setText("Description must be 1000 characters or fewer."); return; }
            if (files.isEmpty()) { error.setText("Add at least one image."); return; }
            List<String> paths = new ArrayList<>(); for (int i = 0; i < files.size(); i++) paths.add(files.get(i).getAbsolutePath());
            Store.add(Store.currentUser, (String) game.getSelectedItem(), (String) type.getSelectedItem(), t, desc.getText().trim(), Math.round(p * 100) / 100.0, paths);
            clear(); home.refresh(); go("HOME"); toast("Listing published!");
        }
    }

    // ===================== QR CODE GENERATOR (versions 1-6, error correction L) =====================
    static class QR {
        static final int[] ECC_LEN = {0, 7, 10, 15, 20, 26, 18}, BLOCKS = {0, 1, 1, 1, 1, 1, 2};
        final int size; final boolean[][] m, fn;

        static int rawCodewords(int v) { int r = (16 * v + 128) * v + 64; if (v >= 2) r -= 25; return r / 8; }
        static void bits(StringBuilder sb, int val, int len) { for (int i = len - 1; i >= 0; i--) sb.append((val >>> i) & 1); }
        static boolean bit(int x, int i) { return ((x >>> i) & 1) != 0; }

        QR(String text) {
            byte[] data = text.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            int v = 1;
            while (v <= 6 && data.length > rawCodewords(v) - ECC_LEN[v] * BLOCKS[v] - 2) v++;
            if (v > 6) throw new IllegalArgumentException("Text too long for this QR encoder");
            size = v * 4 + 17; m = new boolean[size][size]; fn = new boolean[size][size];
            int dataCap = rawCodewords(v) - ECC_LEN[v] * BLOCKS[v];
            StringBuilder bb = new StringBuilder();
            bits(bb, 4, 4); bits(bb, data.length, 8);
            for (byte b : data) bits(bb, b & 0xFF, 8);
            bb.append("0000", 0, Math.min(4, dataCap * 8 - bb.length()));
            while (bb.length() % 8 != 0) bb.append('0');
            for (int pad = 0xEC; bb.length() < dataCap * 8; pad ^= 0xEC ^ 0x11) bits(bb, pad, 8);
            byte[] cw = new byte[dataCap];
            for (int i = 0; i < bb.length(); i++) if (bb.charAt(i) == '1') cw[i >> 3] |= 1 << (7 - (i & 7));
            drawFunctionPatterns(); place(addEcc(cw, v));
            int best = 0, bestPen = Integer.MAX_VALUE;
            for (int k = 0; k < 8; k++) { mask(k); format(k); int p = penalty(); if (p < bestPen) { bestPen = p; best = k; } mask(k); }
            mask(best); format(best);
        }

        static byte[] addEcc(byte[] data, int v) {
            int nb = BLOCKS[v], eccLen = ECC_LEN[v], raw = rawCodewords(v), shortBlocks = nb - raw % nb, shortLen = raw / nb;
            byte[] gen = generator(eccLen); byte[][] blocks = new byte[nb][];
            for (int i = 0, k = 0; i < nb; i++) {
                byte[] dat = Arrays.copyOfRange(data, k, k + shortLen - eccLen + (i < shortBlocks ? 0 : 1)); k += dat.length;
                byte[] blk = new byte[shortLen + 1];
                System.arraycopy(dat, 0, blk, 0, dat.length);
                System.arraycopy(remainder(dat, gen), 0, blk, shortLen + 1 - eccLen, eccLen);
                blocks[i] = blk;
            }
            byte[] out = new byte[raw]; int n = 0;
            for (int i = 0; i <= shortLen; i++)
                for (int j = 0; j < nb; j++) if (i != shortLen - eccLen || j >= shortBlocks) out[n++] = blocks[j][i];
            return out;
        }
        static byte[] generator(int deg) {
            byte[] r = new byte[deg]; r[deg - 1] = 1; int root = 1;
            for (int i = 0; i < deg; i++) {
                for (int j = 0; j < deg; j++) { r[j] = (byte) mul(r[j] & 0xFF, root); if (j + 1 < deg) r[j] ^= r[j + 1]; }
                root = mul(root, 2);
            }
            return r;
        }
        static byte[] remainder(byte[] data, byte[] gen) {
            byte[] r = new byte[gen.length];
            for (byte b : data) {
                int factor = (b ^ r[0]) & 0xFF;
                System.arraycopy(r, 1, r, 0, r.length - 1); r[r.length - 1] = 0;
                for (int i = 0; i < r.length; i++) r[i] ^= (byte) mul(gen[i] & 0xFF, factor);
            }
            return r;
        }
        static int mul(int x, int y) { int z = 0; for (int i = 7; i >= 0; i--) { z = (z << 1) ^ ((z >>> 7) * 0x11D); z ^= ((y >>> i) & 1) * x; } return z; }

        void set(int x, int y, boolean dark) { m[y][x] = dark; fn[y][x] = true; }
        void finder(int cx, int cy) {
            for (int dy = -4; dy <= 4; dy++) for (int dx = -4; dx <= 4; dx++) {
                int d = Math.max(Math.abs(dx), Math.abs(dy)), x = cx + dx, y = cy + dy;
                if (x >= 0 && x < size && y >= 0 && y < size) set(x, y, d != 2 && d != 4);
            }
        }
        void drawFunctionPatterns() {
            for (int i = 0; i < size; i++) { set(6, i, i % 2 == 0); set(i, 6, i % 2 == 0); }
            finder(3, 3); finder(size - 4, 3); finder(3, size - 4);
            if (size > 21) for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++)
                set(size - 7 + dx, size - 7 + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
            format(0);
        }
        void format(int mask) {
            int data = (1 << 3) | mask, rem = data;      // error correction level L = 01
            for (int i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
            int b = ((data << 10) | rem) ^ 0x5412;
            for (int i = 0; i <= 5; i++) set(8, i, bit(b, i));
            set(8, 7, bit(b, 6)); set(8, 8, bit(b, 7)); set(7, 8, bit(b, 8));
            for (int i = 9; i < 15; i++) set(14 - i, 8, bit(b, i));
            for (int i = 0; i < 8; i++) set(size - 1 - i, 8, bit(b, i));
            for (int i = 8; i < 15; i++) set(8, size - 15 + i, bit(b, i));
            set(8, size - 8, true);
        }
        void place(byte[] data) {
            int i = 0;
            for (int right = size - 1; right >= 1; right -= 2) {
                if (right == 6) right = 5;
                for (int vert = 0; vert < size; vert++) for (int j = 0; j < 2; j++) {
                    int x = right - j, y = ((right + 1) & 2) == 0 ? size - 1 - vert : vert;
                    if (!fn[y][x] && i < data.length * 8) { m[y][x] = bit(data[i >>> 3], 7 - (i & 7)); i++; }
                }
            }
        }
        void mask(int k) {
            for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
                boolean inv = switch (k) {
                    case 0 -> (x + y) % 2 == 0; case 1 -> y % 2 == 0; case 2 -> x % 3 == 0; case 3 -> (x + y) % 3 == 0;
                    case 4 -> (x / 3 + y / 2) % 2 == 0; case 5 -> x * y % 2 + x * y % 3 == 0;
                    case 6 -> (x * y % 2 + x * y % 3) % 2 == 0; default -> ((x + y) % 2 + x * y % 3) % 2 == 0;
                };
                if (!fn[y][x] && inv) m[y][x] = !m[y][x];
            }
        }
        int penalty() {   // simplified: long runs, 2x2 blocks, dark/light balance
            int p = 0, dark = 0;
            for (int pass = 0; pass < 2; pass++) for (int a = 0; a < size; a++) {
                int run = 1;
                for (int b = 1; b < size; b++) {
                    boolean cur = pass == 0 ? m[a][b] : m[b][a], prev = pass == 0 ? m[a][b - 1] : m[b - 1][a];
                    if (cur == prev) { run++; if (run == 5) p += 3; else if (run > 5) p++; } else run = 1;
                }
            }
            for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
                if (m[y][x]) dark++;
                if (y + 1 < size && x + 1 < size && m[y][x] == m[y][x + 1] && m[y][x] == m[y + 1][x] && m[y][x] == m[y + 1][x + 1]) p += 3;
            }
            int total = size * size;
            return p + ((Math.abs(dark * 20 - total * 10) + total - 1) / total - 1) * 10;
        }
        /** Renders the code: each module is scale x scale pixels, with a white quiet zone of `quiet` modules around it. */
        BufferedImage toImage(int scale, int quiet) {
            int dim = (size + quiet * 2) * scale;
            BufferedImage im = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = im.createGraphics(); g.setColor(Color.WHITE); g.fillRect(0, 0, dim, dim); g.setColor(Color.BLACK);
            for (int y = 0; y < size; y++) for (int x = 0; x < size; x++)
                if (m[y][x]) g.fillRect((x + quiet) * scale, (y + quiet) * scale, scale, scale);
            g.dispose(); return im;
        }
    }

    public static void main(String[] args) {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win") || os.contains("mac")) try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        UIManager.put("OptionPane.messageFont", f(Font.PLAIN, 13)); UIManager.put("OptionPane.buttonFont", f(Font.BOLD, 12));
        UIManager.put("OptionPane.background", Color.WHITE);
        SwingUtilities.invokeLater(() -> new MarketplaceApp().setVisible(true));
    }
}
