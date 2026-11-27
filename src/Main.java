
import javax.swing.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.event.*;
import java.io.InputStream;
import java.io.IOException;
import java.util.*;
import network.NetworkGameWindow;

/**
 * NEXUS: Naval Combat
 * NEXUS: local pass-and-play and TCP network multiplayer game.
 */
public class Main {
    private static final Color BG = new Color(7, 17, 34);
    private static final Color PANEL = new Color(12, 29, 52);
    private static final Color PANEL2 = new Color(17, 40, 67);
    private static final Color CYAN = new Color(42, 220, 245);
    private static final Color TEXT = new Color(226, 241, 250);
    private static final Color MUTED = new Color(135, 164, 187);
    private static final Color ORANGE = new Color(255, 151, 76);

    private static JFrame frame;
    private static Font ui = new Font("Segoe UI", Font.PLAIN, 14);
    private static Font display = new Font("Segoe UI", Font.BOLD, 34);

    // Loads the NEXUS logo from inside the application.
    private static Image loadAppIcon() {
        try (InputStream in = Main.class.getResourceAsStream("/NEXUS-logo.png")) {
            if (in != null) {
                return ImageIO.read(in);
            }
        } catch (IOException e) {
            System.out.println("Could not load NEXUS logo: " + e.getMessage());
        }
        return null;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(
                    UIManager.getSystemLookAndFeelClassName()
                );
            } catch (Exception ignored) {}

            frame = new JFrame("NEXUS: Naval Combat");

            Image appIcon = loadAppIcon();
            if (appIcon != null) {
                frame.setIconImage(appIcon);
            }

            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setMinimumSize(new Dimension(940, 680));
            frame.setSize(1120, 760);
            frame.setLocationRelativeTo(null);

            showMenu();
            frame.setVisible(true);
        });
    }

    private static void showMenu() {
        JPanel root = new MenuBackgroundPanel();
        root.setLayout(new BorderLayout());
        root.setBorder(BorderFactory.createEmptyBorder(35, 55, 35, 55));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        top.setOpaque(false);

        JLabel mark = new JLabel("N");
        mark.setFont(new Font("Segoe UI", Font.BOLD, 26));
        mark.setForeground(BG);
        mark.setHorizontalAlignment(SwingConstants.CENTER);
        mark.setOpaque(true);
        mark.setBackground(CYAN);
        mark.setPreferredSize(new Dimension(48, 48));
        top.add(mark);

        JLabel brand = new JLabel("  NEXUS  /  NAVAL COMBAT");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 15));
        brand.setForeground(TEXT);
        top.add(brand);

        root.add(top, BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.add(Box.createVerticalGlue());

        JLabel eyebrow = label("TACTICAL WARFARE SIMULATOR", 12, CYAN, true);
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(eyebrow);
        center.add(Box.createVerticalStrut(12));

        JLabel title = new JLabel("COMMAND THE");
        title.setFont(new Font("Segoe UI", Font.BOLD, 48));
        title.setForeground(TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(title);

        JLabel title2 = new JLabel("OCEAN.");
        title2.setFont(new Font("Segoe UI", Font.BOLD, 58));
        title2.setForeground(CYAN);
        title2.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(title2);
        center.add(Box.createVerticalStrut(16));

        JLabel desc = new JLabel(
            "<html>Outthink your opponent. Track the fleet. Make every shot count.</html>"
        );
        desc.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        desc.setForeground(MUTED);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(desc);
        center.add(Box.createVerticalStrut(32));

        JButton play = actionButton("START LOCAL MATCH");
        play.setAlignmentX(Component.LEFT_ALIGNMENT);
        play.addActionListener(e -> startLocalGame());
        center.add(play);
        center.add(Box.createVerticalStrut(12));

        JButton network = secondaryButton("START NETWORK MATCH");
        network.setAlignmentX(Component.LEFT_ALIGNMENT);
        network.addActionListener(e -> startNetworkGame());
        center.add(network);
        center.add(Box.createVerticalStrut(12));

        JButton rules = secondaryButton("HOW TO PLAY");
        rules.setAlignmentX(Component.LEFT_ALIGNMENT);
        rules.addActionListener(e -> showRules());
        center.add(rules);
        center.add(Box.createVerticalStrut(12));

        JButton exit = secondaryButton("EXIT");
        exit.setAlignmentX(Component.LEFT_ALIGNMENT);
        exit.addActionListener(e -> System.exit(0));
        center.add(exit);
        center.add(Box.createVerticalGlue());

        root.add(center, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);

        JLabel status = label("NEXUS SYSTEMS  •  BUILD 01", 11, MUTED, true);
        footer.add(status, BorderLayout.WEST);

        JLabel mode = label("LOCAL + NETWORK PLAY", 11, CYAN, true);
        footer.add(mode, BorderLayout.EAST);

        root.add(footer, BorderLayout.SOUTH);

        frame.setContentPane(root);
        frame.revalidate();
        frame.repaint();
    }

    private static void showRules() {
        JOptionPane.showMessageDialog(
            frame,
            "MISSION BRIEFING\n\n"
            + "• Each player commands a fleet of five ships.\n"
            + "• Players take turns firing at one coordinate on the enemy grid.\n"
            + "• Orange marks a hit. Blue marks a miss.\n"
            + "• Sink every enemy ship to win.\n\n"
            + "LOCAL MATCH: pass-and-play on one computer.\n"
            + "NETWORK MATCH: connect two players through a TCP server.\n"
            + "For network play, start the NEXUS server first, then connect both players.",
            "HOW TO PLAY",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    private static void startLocalGame() {
        GamePanel game = new GamePanel();
        frame.setContentPane(game);
        frame.revalidate();
        frame.repaint();
    }

    // Opens multiplayer and restores the NEXUS menu when that session ends.
    private static void startNetworkGame() {
        frame.setVisible(false);

        NetworkGameWindow.launch(() -> {
            showMenu();
            frame.setVisible(true);
            frame.toFront();
        });
    }

    private static JLabel label(
        String text, int size, Color color, boolean bold
    ) {
        JLabel l = new JLabel(text);
        l.setFont(new Font(
            "Segoe UI", bold ? Font.BOLD : Font.PLAIN, size
        ));
        l.setForeground(color);
        return l;
    }

    private static JButton actionButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 15));
        b.setForeground(new Color(4, 23, 39));
        b.setBackground(new Color(62, 224, 248));
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setFocusPainted(false);

        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(
                new Color(150, 247, 255), 2
            ),
            BorderFactory.createEmptyBorder(12, 22, 12, 22)
        ));

        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(330, 52));
        b.setPreferredSize(new Dimension(330, 52));

        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                b.setBackground(new Color(120, 239, 255));
            }

            public void mouseExited(MouseEvent e) {
                b.setBackground(new Color(62, 224, 248));
            }
        });

        return b;
    }

    private static JButton secondaryButton(String text) {
        JButton b = new JButton(text);

        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setForeground(new Color(225, 245, 255));
        b.setBackground(new Color(12, 35, 61));

        // Prevent Windows from overriding our button colours.
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setFocusPainted(false);
        b.setBorderPainted(true);

        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(
                new Color(42, 220, 245), 1
            ),
            BorderFactory.createEmptyBorder(12, 20, 12, 20)
        ));

        b.setPreferredSize(new Dimension(260, 48));
        b.setMaximumSize(new Dimension(260, 48));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        b.getModel().addChangeListener(e -> {
            if (b.getModel().isPressed()) {
                b.setBackground(new Color(8, 65, 88));
            } else if (b.getModel().isRollover()) {
                b.setBackground(new Color(22, 75, 105));
            } else {
                b.setBackground(new Color(12, 35, 61));
            }
        });

        b.setRolloverEnabled(true);
        return b;
    }

    private static class MenuBackgroundPanel extends JPanel {
        MenuBackgroundPanel() {
            setOpaque(true);
            setBackground(BG);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
            );

            int w = getWidth();
            int h = getHeight();

            g.setPaint(new GradientPaint(
                0, 0, new Color(3, 13, 31),
                0, h, new Color(5, 39, 65)
            ));
            g.fillRect(0, 0, w, h);

            g.setPaint(new RadialGradientPaint(
                new Point(Math.max(1, (int)(w * 0.79)), (int)(h * 0.69)),
                Math.max(120, w / 2),
                new float[]{0f, 1f},
                new Color[]{
                    new Color(15, 126, 166, 105),
                    new Color(4, 15, 34, 0)
                }
            ));
            g.fillRect(0, 0, w, h);

            int radarX = (int)(w * 0.79);
            int radarY = (int)(h * 0.29);
            int radarSize = Math.min(w, h) / 2;

            g.setStroke(new BasicStroke(1.2f));

            for (int i = 1; i <= 5; i++) {
                int d = radarSize * i / 5;
                g.setColor(new Color(48, 190, 225, 35));
                g.drawOval(radarX - d, radarY - d, d * 2, d * 2);
            }

            g.setColor(new Color(55, 190, 225, 30));
            g.drawLine(
                radarX - radarSize, radarY,
                radarX + radarSize, radarY
            );
            g.drawLine(
                radarX, radarY - radarSize,
                radarX, radarY + radarSize
            );

            g.setPaint(new GradientPaint(
                radarX, radarY, new Color(58, 225, 255, 90),
                radarX + radarSize, radarY + radarSize,
                new Color(58, 225, 255, 0)
            ));

            g.fillArc(
                radarX - radarSize, radarY - radarSize,
                radarSize * 2, radarSize * 2, 25, 35
            );

            int horizon = (int)(h * 0.64);
            g.setColor(new Color(40, 177, 211, 65));
            g.drawLine(0, horizon, w, horizon);

            g.setStroke(new BasicStroke(1f));

            for (int i = 0; i < 13; i++) {
                int y = horizon + 12
                    + i * Math.max(5, (h - horizon) / 15);

                g.setColor(new Color(
                    55, 178, 211, Math.max(8, 34 - i * 2)
                ));

                g.drawLine(
                    (i * 37) % Math.max(1, w / 3),
                    y,
                    w - ((i * 53) % Math.max(1, w / 3)),
                    y + (i % 2 == 0 ? 2 : -2)
                );
            }

            int shipBase = (int)(h * 0.72);
            int shipLeft = (int)(w * 0.61);
            int shipRight = (int)(w * 0.96);

            Polygon hull = new Polygon(
                new int[]{
                    shipLeft, shipRight,
                    shipRight - 28, shipLeft + 48
                },
                new int[]{
                    shipBase - 12, shipBase - 12,
                    shipBase + 25, shipBase + 25
                },
                4
            );

            g.setColor(new Color(2, 10, 22, 205));
            g.fillPolygon(hull);
            g.setColor(new Color(38, 105, 137, 150));
            g.drawPolygon(hull);

            g.setColor(new Color(3, 15, 29, 220));
            g.fillRoundRect(
                (int)(w * 0.73), (int)(h * 0.57),
                (int)(w * 0.13), (int)(h * 0.12), 8, 8
            );
            g.fillRect(
                (int)(w * 0.77), (int)(h * 0.50),
                (int)(w * 0.055), (int)(h * 0.08)
            );
            g.fillRect(
                (int)(w * 0.795), (int)(h * 0.39),
                5, (int)(h * 0.12)
            );

            g.setStroke(new BasicStroke(3f));
            g.drawLine(
                (int)(w * 0.795), (int)(h * 0.42),
                (int)(w * 0.83), (int)(h * 0.35)
            );
            g.drawLine(
                (int)(w * 0.795), (int)(h * 0.42),
                (int)(w * 0.76), (int)(h * 0.35)
            );

            g.setStroke(new BasicStroke(5f));
            g.drawLine(
                (int)(w * 0.75), (int)(h * 0.55),
                (int)(w * 0.69), (int)(h * 0.52)
            );
            g.drawLine(
                (int)(w * 0.82), (int)(h * 0.55),
                (int)(w * 0.88), (int)(h * 0.52)
            );

            g.setPaint(new GradientPaint(
                0, 0, new Color(2, 12, 29, 100),
                (int)(w * 0.68), 0,
                new Color(2, 12, 29, 225)
            ));
            g.fillRect(0, 0, (int)(w * 0.72), h);

            g.dispose();
        }
    }

    private static class GamePanel extends JPanel {
        private final int SIZE = 10;
        private final int[] shipLengths = {5, 4, 3, 3, 2};

        private final boolean[][][] ships =
            new boolean[2][SIZE][SIZE];

        private final boolean[][][] shots =
            new boolean[2][SIZE][SIZE];

        private final boolean[][][] hits =
            new boolean[2][SIZE][SIZE];

        private int player = 0;
        private int[] sunk = new int[2];

        private JLabel turnLabel;
        private JLabel infoLabel;
        private GridCanvas grid;

        GamePanel() {
            setBackground(BG);
            setLayout(new BorderLayout(0, 18));
            setBorder(
                BorderFactory.createEmptyBorder(22, 30, 24, 30)
            );

            placeFleet(0);
            placeFleet(1);

            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);

            JButton back = secondaryButton("← MENU");
            back.setPreferredSize(new Dimension(110, 38));
            back.addActionListener(e -> showMenu());
            header.add(back, BorderLayout.WEST);

            JLabel heading = label(
                "TACTICAL OPERATIONS", 15, TEXT, true
            );
            heading.setHorizontalAlignment(SwingConstants.CENTER);
            header.add(heading, BorderLayout.CENTER);

            JLabel live = label(
                "● SYSTEM ONLINE", 11, CYAN, true
            );
            header.add(live, BorderLayout.EAST);

            add(header, BorderLayout.NORTH);

            JPanel body = new JPanel(new BorderLayout(0, 14));
            body.setOpaque(false);

            JPanel status = new JPanel(new BorderLayout());
            status.setOpaque(false);

            turnLabel = label(
                "PLAYER 1  /  YOUR TURN", 19, CYAN, true
            );
            infoLabel = label(
                "Select a coordinate on the enemy radar.",
                12, MUTED, false
            );

            JPanel labels = new JPanel();
            labels.setOpaque(false);
            labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
            labels.add(turnLabel);
            labels.add(Box.createVerticalStrut(5));
            labels.add(infoLabel);

            status.add(labels, BorderLayout.WEST);
            body.add(status, BorderLayout.NORTH);

            grid = new GridCanvas();

            JPanel gridWrap = new JPanel(new GridBagLayout());
            gridWrap.setOpaque(false);
            gridWrap.add(grid);
            body.add(gridWrap, BorderLayout.CENTER);

            JPanel legend = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 22, 0)
            );
            legend.setOpaque(false);
            legend.add(legendItem(ORANGE, "HIT"));
            legend.add(legendItem(CYAN, "MISS"));
            legend.add(legendItem(
                new Color(46, 83, 112), "UNFIRED"
            ));

            body.add(legend, BorderLayout.SOUTH);
            add(body, BorderLayout.CENTER);
        }

        private JPanel legendItem(Color c, String text) {
            JPanel p = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 6, 0)
            );
            p.setOpaque(false);

            JLabel dot = new JLabel("●");
            dot.setForeground(c);
            p.add(dot);
            p.add(label(text, 10, MUTED, true));

            return p;
        }

        private void placeFleet(int p) {
            Random r = new Random();

            for (int len : shipLengths) {
                boolean done = false;
                int attempts = 0;

                while (!done && attempts++ < 1000) {
                    boolean horizontal = r.nextBoolean();
                    int row = r.nextInt(SIZE);
                    int col = r.nextInt(SIZE);

                    int endRow = row + (horizontal ? 0 : len - 1);
                    int endCol = col + (horizontal ? len - 1 : 0);

                    if (endRow >= SIZE || endCol >= SIZE) continue;

                    boolean clear = true;

                    for (int i = 0; i < len; i++) {
                        int rr = row + (horizontal ? 0 : i);
                        int cc = col + (horizontal ? i : 0);

                        if (ships[p][rr][cc]) clear = false;
                    }

                    if (clear) {
                        for (int i = 0; i < len; i++) {
                            int rr = row + (horizontal ? 0 : i);
                            int cc = col + (horizontal ? i : 0);
                            ships[p][rr][cc] = true;
                        }
                        done = true;
                    }
                }
            }
        }

        private void fire(int row, int col) {
            int target = 1 - player;

            if (shots[target][row][col]) return;

            shots[target][row][col] = true;
            boolean hit = ships[target][row][col];

            if (hit) {
                hits[target][row][col] = true;

                infoLabel.setText(
                    "DIRECT HIT. Enemy vessel located at "
                    + (char)('A' + row) + (col + 1) + "."
                );
                infoLabel.setForeground(ORANGE);

                if (allSunk(target)) {
                    grid.repaint();

                    JOptionPane.showMessageDialog(
                        frame,
                        "PLAYER " + (player + 1)
                        + " WINS\n\nEnemy fleet neutralised.",
                        "MISSION COMPLETE",
                        JOptionPane.INFORMATION_MESSAGE
                    );

                    showMenu();
                    return;
                }
            } else {
                infoLabel.setText(
                    "Water impact. No vessel detected at "
                    + (char)('A' + row) + (col + 1) + "."
                );
                infoLabel.setForeground(CYAN);
            }

            player = target;
            turnLabel.setText(
                "PLAYER " + (player + 1) + "  /  YOUR TURN"
            );

            grid.repaint();

            javax.swing.Timer timer = new javax.swing.Timer(450, e -> {
                JOptionPane.showMessageDialog(
                    frame,
                    "Pass control to PLAYER " + (player + 1)
                    + ".\n\nPress OK when ready.",
                    "CHANGE OF COMMAND",
                    JOptionPane.INFORMATION_MESSAGE
                );
                grid.repaint();
            });

            timer.setRepeats(false);
            timer.start();
        }

        private boolean allSunk(int p) {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    if (ships[p][r][c] && !hits[p][r][c]) {
                        return false;
                    }
                }
            }
            return true;
        }

        private class GridCanvas extends JPanel {
            private final int cell = 43;
            private final int left = 42;
            private final int top = 32;

            GridCanvas() {
                setPreferredSize(new Dimension(
                    left + SIZE * cell + 4,
                    top + SIZE * cell + 4
                ));

                setBackground(PANEL);
                setCursor(
                    Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR)
                );

                addMouseListener(new MouseAdapter() {
                    public void mouseClicked(MouseEvent e) {
                        int c = (e.getX() - left) / cell;
                        int r = (e.getY() - top) / cell;

                        if (e.getX() >= left && e.getY() >= top
                            && r >= 0 && r < SIZE
                            && c >= 0 && c < SIZE) {
                            fire(r, c);
                        }
                    }
                });
            }

            protected void paintComponent(Graphics g) {
                super.paintComponent(g);

                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
                );

                g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                g2.setColor(MUTED);

                for (int c = 0; c < SIZE; c++) {
                    g2.drawString(
                        String.valueOf(c + 1),
                        left + c * cell + 16, 20
                    );
                }

                for (int r = 0; r < SIZE; r++) {
                    g2.drawString(
                        String.valueOf((char)('A' + r)),
                        15, top + r * cell + 25
                    );
                }

                int target = 1 - player;

                for (int r = 0; r < SIZE; r++) {
                    for (int c = 0; c < SIZE; c++) {
                        int x = left + c * cell;
                        int y = top + r * cell;

                        g2.setColor(new Color(13, 37, 62));
                        g2.fillRoundRect(
                            x + 2, y + 2,
                            cell - 4, cell - 4, 7, 7
                        );

                        if (shots[target][r][c]) {
                            if (hits[target][r][c]) {
                                g2.setColor(new Color(92, 45, 36));
                                g2.fillRoundRect(
                                    x + 2, y + 2,
                                    cell - 4, cell - 4, 7, 7
                                );

                                g2.setColor(ORANGE);
                                g2.setStroke(new BasicStroke(3f));
                                g2.drawLine(
                                    x + 13, y + 13,
                                    x + 30, y + 30
                                );
                                g2.drawLine(
                                    x + 30, y + 13,
                                    x + 13, y + 30
                                );
                            } else {
                                g2.setColor(CYAN);
                                g2.fillOval(x + 18, y + 18, 7, 7);
                            }
                        } else {
                            g2.setColor(new Color(33, 72, 102));
                            g2.drawRoundRect(
                                x + 2, y + 2,
                                cell - 4, cell - 4, 7, 7
                            );
                        }
                    }
                }

                g2.setColor(new Color(42, 220, 245, 45));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(
                    left, top,
                    SIZE * cell, SIZE * cell, 10, 10
                );

                g2.dispose();
            }
        }
    }
}
