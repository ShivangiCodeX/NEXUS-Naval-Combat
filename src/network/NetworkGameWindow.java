
package network;

import javax.swing.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class NetworkGameWindow {

    private static final int SIZE = 10;

    private static final int[] SHIP_LENGTHS = {5, 4, 3, 3, 2};

    private static final String[] SHIP_NAMES = {
        "Carrier", "Battleship", "Cruiser", "Submarine", "Destroyer"
    };

    private static final Color BG = new Color(7, 17, 34);
    private static final Color PANEL = new Color(12, 29, 52);
    private static final Color CYAN = new Color(42, 220, 245);
    private static final Color TEXT = new Color(226, 241, 250);
    private static final Color MUTED = new Color(135, 164, 187);
    private static final Color ORANGE = new Color(255, 151, 76);
    private static final Color SHIP = new Color(22, 105, 133);
    private static final Color HIT_BG = new Color(92, 45, 36);
    private static final Color MISS_BG = new Color(12, 61, 78);
    private static final Color WATER_BG = new Color(13, 37, 62);

    private final Socket socket;
    private final BufferedReader input;
    private final PrintWriter output;

    private final JButton[][] enemyCells = new JButton[SIZE][SIZE];
    private final JButton[][] ownCells = new JButton[SIZE][SIZE];

    private final boolean[][] fired = new boolean[SIZE][SIZE];
    private final boolean[][] ownShips = new boolean[SIZE][SIZE];

    private JFrame frame;
    private JLabel statusLabel;
    private JLabel infoLabel;
    private JLabel placementLabel;

    private JButton rotateButton;
    private JButton resetButton;
    private JButton readyButton;

    private int playerNumber;
    private int currentShipIndex = 0;

    private boolean horizontal = true;
    private boolean placementPhase = false;
    private boolean placementSubmitted = false;
    private boolean myTurn = false;
    private boolean gameOver = false;
    private boolean fleetReceived = false;
    private final Runnable returnToMenu;
    private boolean returnCallbackUsed = false;

    private NetworkGameWindow(
        Socket socket,
        BufferedReader input,
        PrintWriter output,
        int playerNumber,
        Runnable returnToMenu
    ) {
        this.socket = socket;
        this.input = input;
        this.output = output;
        this.playerNumber = playerNumber;
        this.returnToMenu = returnToMenu;

        createWindow();
        startListener();
    }

    private Image loadAppIcon() {
        try (InputStream in = getClass().getResourceAsStream("/NEXUS-logo.png")) {
            if (in != null) {
                return ImageIO.read(in);
            }
        } catch (IOException e) {
            System.out.println("Could not load NEXUS logo: " + e.getMessage());
        }
        return null;
    }

    // Opens the multiplayer connection without freezing the Swing interface.
    public static void launch(Runnable returnToMenu) {
        String serverIP = JOptionPane.showInputDialog(
            null,
            "Enter the server computer's IP address:\nUse localhost if the server is on this computer.",
            "localhost"
        );

        if (serverIP == null || serverIP.trim().isEmpty()) {
            runReturnCallback(returnToMenu);
            return;
        }

        final String address = serverIP.trim();

        Thread connector = new Thread(() -> {
            Socket socket = new Socket();
            try {
               
                socket.connect(new InetSocketAddress(address, 5000), 5000);
                socket.setSoTimeout(7000);

                BufferedReader input = new BufferedReader(
                    new InputStreamReader(socket.getInputStream())
                );
                PrintWriter output = new PrintWriter(
                    socket.getOutputStream(), true
                );

                String welcome = input.readLine();
                if (welcome == null || !welcome.startsWith("WELCOME|")) {
                    throw new IOException("The server did not send a valid welcome message.");
                }

                String[] welcomeParts = welcome.split("\\|");
                if (welcomeParts.length < 2) {
                    throw new IOException("The server response was incomplete.");
                }

                int player = Integer.parseInt(welcomeParts[1]);
                socket.setSoTimeout(0);

                SwingUtilities.invokeLater(() ->
                    new NetworkGameWindow(socket, input, output, player, returnToMenu)
                );

            } catch (SocketTimeoutException e) {
                closeQuietly(socket);
                showConnectionError(
                    "The server did not respond in time. Check that the server is running and try again.",
                    returnToMenu
                );
            } catch (NumberFormatException | IOException e) {
                closeQuietly(socket);
                showConnectionError(
                    "Unable to connect to the NEXUS server at " + address + ":5000.\n"
                    + e.getMessage() + "\n\nCheck the IP address, server status, and firewall settings.",
                    returnToMenu
                );
            }
        }, "NEXUS-Server-Connector");

        connector.setDaemon(true);
        connector.start();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> launch(null));
    }

    private static void showConnectionError(String message, Runnable callback) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(
                null, message, "CONNECTION ERROR", JOptionPane.ERROR_MESSAGE
            );
            runReturnCallback(callback);
        });
    }

    private static void runReturnCallback(Runnable callback) {
        if (callback != null) callback.run();
    }

    private static void closeQuietly(Socket socket) {
        try { socket.close(); } catch (IOException ignored) {}
    }

    private void createWindow() {

        frame = new JFrame("NEXUS: Naval Combat");

        // Apply the NEXUS logo to the multiplayer window.
        Image appIcon = loadAppIcon();
        if (appIcon != null) {
            frame.setIconImage(appIcon);
        }

        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setSize(1150, 800);
        frame.setMinimumSize(new Dimension(950, 700));
        frame.setLocationRelativeTo(null);

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                confirmExit();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                gameOver = true;
                closeQuietly(socket);
                notifyReturnToMenu();
            }
        });

        JPanel root = new JPanel(new BorderLayout(15, 15));
        root.setBackground(BG);
        root.setBorder(
            BorderFactory.createEmptyBorder(22, 25, 22, 25)
        );

        JLabel title = new JLabel(
            "NEXUS  /  MULTIPLAYER NAVAL COMBAT",
            SwingConstants.CENTER
        );

        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(CYAN);
        root.add(title, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(10, 15));
        center.setOpaque(false);

        JPanel information = new JPanel();
        information.setOpaque(false);
        information.setLayout(
            new BoxLayout(information, BoxLayout.Y_AXIS)
        );

        statusLabel = new JLabel("WAITING FOR OPPONENT...");
        statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 19));
        statusLabel.setForeground(CYAN);

        infoLabel = new JLabel("Connecting to the server...");
        infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        infoLabel.setForeground(MUTED);

        placementLabel = new JLabel(" ");
        placementLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        placementLabel.setForeground(TEXT);

        information.add(statusLabel);
        information.add(Box.createVerticalStrut(7));
        information.add(infoLabel);
        information.add(Box.createVerticalStrut(7));
        information.add(placementLabel);

        center.add(information, BorderLayout.NORTH);

        JPanel boards = new JPanel(new GridLayout(1, 2, 20, 0));
        boards.setOpaque(false);

        JPanel ownBoardPanel = createBoardPanel(
            "YOUR FLEET", ownCells, false
        );

        JPanel enemyBoardPanel = createBoardPanel(
            "ENEMY RADAR", enemyCells, true
        );

        boards.add(ownBoardPanel);
        boards.add(enemyBoardPanel);

        center.add(boards, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel();
        bottomPanel.setOpaque(false);
        bottomPanel.setLayout(
            new BoxLayout(bottomPanel, BoxLayout.Y_AXIS)
        );

        JPanel controls = new JPanel(
            new FlowLayout(FlowLayout.CENTER, 12, 8)
        );
        controls.setOpaque(false);

        rotateButton = createControlButton("ROTATE");
        resetButton = createControlButton("RESET FLEET");
        readyButton = createControlButton("READY");

        rotateButton.addActionListener(e -> {

            if (placementPhase && !placementSubmitted) {

                horizontal = !horizontal;

                infoLabel.setText(
                    "Ship direction: "
                    + (horizontal ? "HORIZONTAL" : "VERTICAL")
                );

                updatePlacementLabel();
            }
        });

        resetButton.addActionListener(e -> resetFleet());
        readyButton.addActionListener(e -> submitFleet());

        rotateButton.setEnabled(false);
        resetButton.setEnabled(false);
        readyButton.setEnabled(false);

        controls.add(rotateButton);
        controls.add(resetButton);
        controls.add(readyButton);

        JLabel legend = new JLabel(
            "BLUE = YOUR SHIP       "
            + "HIT = ENEMY SHIP       "
            + "MISS = EMPTY WATER",
            SwingConstants.CENTER
        );

        legend.setForeground(MUTED);
        legend.setFont(new Font("Segoe UI", Font.BOLD, 12));

        bottomPanel.add(controls);
        bottomPanel.add(legend);

        center.add(bottomPanel, BorderLayout.SOUTH);

        root.add(center, BorderLayout.CENTER);

        JButton exit = new JButton("EXIT MATCH");
        exit.setFont(new Font("Segoe UI", Font.BOLD, 13));
        exit.addActionListener(e -> confirmExit());

        root.add(exit, BorderLayout.SOUTH);

        frame.setContentPane(root);
        frame.setVisible(true);
    }

    private void confirmExit() {
        int choice = JOptionPane.showConfirmDialog(
            frame,
            "Exit this multiplayer session and return to the NEXUS menu?",
            "EXIT MATCH",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (choice == JOptionPane.YES_OPTION) {
            gameOver = true;
            closeQuietly(socket);
            frame.dispose();
        }
    }

    private void notifyReturnToMenu() {
        if (!returnCallbackUsed && returnToMenu != null) {
            returnCallbackUsed = true;
            returnToMenu.run();
        }
    }

    private JButton createControlButton(String text) {

        JButton button = new JButton(text);

        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setForeground(CYAN);
        button.setBackground(PANEL);
        button.setFocusPainted(false);
        button.setBorder(
            BorderFactory.createLineBorder(CYAN, 1)
        );
        button.setPreferredSize(new Dimension(145, 38));

        return button;
    }

    private JPanel createBoardPanel(
        String heading,
        JButton[][] grid,
        boolean isEnemyBoard
    ) {

        JPanel panel = new JPanel(new BorderLayout(5, 10));
        panel.setBackground(PANEL);
        panel.setBorder(
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        );

        JLabel label = new JLabel(heading, SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.BOLD, 16));
        label.setForeground(CYAN);

        panel.add(label, BorderLayout.NORTH);

        JPanel board = new JPanel(new GridLayout(SIZE, SIZE, 3, 3));
        board.setBackground(PANEL);

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {

                final int row = r;
                final int col = c;

                JButton button = new JButton();

                button.setText(
                    String.valueOf((char)('A' + r)) + (c + 1)
                );

                button.setFont(new Font("Segoe UI", Font.BOLD, 11));
                button.setForeground(TEXT);
                button.setBackground(WATER_BG);
                button.setFocusPainted(false);
                button.setMargin(new Insets(0, 0, 0, 0));

                button.setBorder(
                    BorderFactory.createLineBorder(
                        new Color(33, 72, 102)
                    )
                );

                button.setEnabled(false);

                if (isEnemyBoard) {

                    button.addActionListener(e -> attack(row, col));
                    enemyCells[r][c] = button;

                } else {

                    button.addActionListener(e -> placeShip(row, col));
                    ownCells[r][c] = button;
                }

                board.add(button);
            }
        }

        panel.add(board, BorderLayout.CENTER);

        return panel;
    }

    private void beginPlacement() {

        placementPhase = true;
        placementSubmitted = false;
        currentShipIndex = 0;
        horizontal = true;

        statusLabel.setText("SHIP DEPLOYMENT");
        infoLabel.setText(
            "Click your board to place your first ship."
        );

        updatePlacementLabel();

        rotateButton.setEnabled(true);
        resetButton.setEnabled(true);
        readyButton.setEnabled(false);

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {

                ownCells[r][c].setEnabled(true);
                enemyCells[r][c].setEnabled(false);
            }
        }
    }

    private void placeShip(int row, int col) {

        if (!placementPhase ||
            placementSubmitted ||
            currentShipIndex >= SHIP_LENGTHS.length) {
            return;
        }

        int length = SHIP_LENGTHS[currentShipIndex];

        int endRow = row + (horizontal ? 0 : length - 1);
        int endCol = col + (horizontal ? length - 1 : 0);

        if (endRow >= SIZE || endCol >= SIZE) {

            infoLabel.setText(
                "Ship does not fit there. Choose another starting cell."
            );

            return;
        }

        for (int i = 0; i < length; i++) {

            int r = row + (horizontal ? 0 : i);
            int c = col + (horizontal ? i : 0);

            if (ownShips[r][c]) {

                infoLabel.setText(
                    "Ships cannot overlap. Choose another location."
                );

                return;
            }

            int[][] directions = {
                {-1, 0}, {1, 0}, {0, -1}, {0, 1}
            };

            for (int[] direction : directions) {

                int nr = r + direction[0];
                int nc = c + direction[1];

                if (nr >= 0 && nr < SIZE &&
                    nc >= 0 && nc < SIZE &&
                    ownShips[nr][nc]) {

                    infoLabel.setText(
                        "Leave one cell between ships. Diagonal contact is allowed."
                    );

                    return;
                }
            }
        }

        for (int i = 0; i < length; i++) {

            int r = row + (horizontal ? 0 : i);
            int c = col + (horizontal ? i : 0);

            ownShips[r][c] = true;

            ownCells[r][c].setText("SHIP");
            ownCells[r][c].setForeground(CYAN);
            ownCells[r][c].setBackground(SHIP);
            ownCells[r][c].setEnabled(false);
        }

        currentShipIndex++;

        if (currentShipIndex == SHIP_LENGTHS.length) {

            placementLabel.setText("ALL FIVE SHIPS PLACED!");

            infoLabel.setText(
                "Your fleet is ready. Press READY to submit it."
            );

            readyButton.setEnabled(true);

        } else {

            infoLabel.setText(
                SHIP_NAMES[currentShipIndex]
                + " (" + SHIP_LENGTHS[currentShipIndex]
                + " cells): choose a starting position."
            );

            updatePlacementLabel();
        }
    }

    private void updatePlacementLabel() {

        if (currentShipIndex < SHIP_LENGTHS.length) {

            placementLabel.setText(
                "NEXT SHIP: "
                + SHIP_NAMES[currentShipIndex]
                + "  |  LENGTH: "
                + SHIP_LENGTHS[currentShipIndex]
                + "  |  DIRECTION: "
                + (horizontal ? "HORIZONTAL" : "VERTICAL")
            );
        }
    }

    private void resetFleet() {

        if (!placementPhase || placementSubmitted) {
            return;
        }

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {

                ownShips[r][c] = false;

                ownCells[r][c].setText(
                    String.valueOf((char)('A' + r)) + (c + 1)
                );

                ownCells[r][c].setForeground(TEXT);
                ownCells[r][c].setBackground(WATER_BG);
                ownCells[r][c].setEnabled(true);
            }
        }

        currentShipIndex = 0;
        horizontal = true;

        readyButton.setEnabled(false);

        infoLabel.setText(
            "Fleet cleared. Start placing your ships again."
        );

        updatePlacementLabel();
    }

    private void submitFleet() {

        if (currentShipIndex != SHIP_LENGTHS.length ||
            placementSubmitted) {
            return;
        }

        StringBuilder layout = new StringBuilder();

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                layout.append(ownShips[r][c] ? '1' : '0');
            }
        }

        output.println("PLACE|" + layout);

        placementSubmitted = true;

        statusLabel.setText("FLEET SUBMITTED");
        infoLabel.setText(
            "Your fleet has been sent. Waiting for the other player..."
        );

        placementLabel.setText("WAITING FOR OPPONENT");

        rotateButton.setEnabled(false);
        resetButton.setEnabled(false);
        readyButton.setEnabled(false);

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                ownCells[r][c].setEnabled(false);
            }
        }
    }

    private void receiveFleet(String fleetData) {

        if (fleetData.length() != SIZE * SIZE) {
            infoLabel.setText("Invalid fleet information received.");
            return;
        }

        for (int i = 0; i < fleetData.length(); i++) {

            int row = i / SIZE;
            int col = i % SIZE;

            ownShips[row][col] = fleetData.charAt(i) == '1';

            if (ownShips[row][col]) {

                ownCells[row][col].setText("SHIP");
                ownCells[row][col].setForeground(CYAN);
                ownCells[row][col].setBackground(SHIP);
            }
        }

        fleetReceived = true;
        placementPhase = false;

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                ownCells[r][c].setEnabled(false);
            }
        }

        infoLabel.setText(
            "Your fleet has been deployed. Prepare for battle."
        );
    }

    private void attack(int row, int col) {

        if (!myTurn || gameOver || fired[row][col]) {
            return;
        }

        fired[row][col] = true;
        myTurn = false;

        enemyCells[row][col].setEnabled(false);
        enemyCells[row][col].setText("...");
        enemyCells[row][col].setBackground(PANEL);

        output.println("FIRE|" + row + "|" + col);

        updateStatus();

        infoLabel.setText("Attack sent. Waiting for result...");
    }

    private void startListener() {

        Thread listener = new Thread(() -> {

            try {

                String message;

                while ((message = input.readLine()) != null) {

                    String[] parts = message.split("\\|");

                    SwingUtilities.invokeLater(() ->
                        handleMessage(parts)
                    );
                }

                if (!gameOver) {

                    SwingUtilities.invokeLater(() -> {

                        gameOver = true;
                        statusLabel.setText("CONNECTION CLOSED");
                        infoLabel.setText("The server connection has ended.");
                        disableBoard();
                        JOptionPane.showMessageDialog(
                            frame,
                            "The server connection has ended. Returning to the NEXUS menu.",
                            "CONNECTION CLOSED",
                            JOptionPane.INFORMATION_MESSAGE
                        );
                        frame.dispose();
                    });
                }

            } catch (IOException e) {

                if (!gameOver) {

                    SwingUtilities.invokeLater(() -> {

                        gameOver = true;
                        statusLabel.setText("CONNECTION LOST");
                        infoLabel.setText("Connection to the server was lost.");
                        disableBoard();
                        JOptionPane.showMessageDialog(
                            frame,
                            "Connection to the server was lost. Returning to the NEXUS menu.",
                            "CONNECTION LOST",
                            JOptionPane.WARNING_MESSAGE
                        );
                        frame.dispose();
                    });
                }
            }
        });

        listener.setDaemon(true);
        listener.start();
    }

    private void handleMessage(String[] parts) {

        switch (parts[0]) {

            case "PLACE_SHIPS":

                beginPlacement();
                break;

            case "PLACE_OK":

                statusLabel.setText("FLEET ACCEPTED");
                infoLabel.setText(
                    "Server accepted your fleet. Waiting for opponent..."
                );

                break;

            case "PLACE_ERROR":

                placementSubmitted = false;

                statusLabel.setText("PLACEMENT REJECTED");

                infoLabel.setText(
                    parts.length > 1
                    ? parts[1]
                    : "Invalid fleet. Please reset and try again."
                );

                rotateButton.setEnabled(true);
                resetButton.setEnabled(true);
                readyButton.setEnabled(true);

                break;

            case "FLEET":

                receiveFleet(parts[1]);
                break;

            case "START":

                statusLabel.setText("BATTLE STARTED");

                infoLabel.setText(
                    fleetReceived
                    ? "Select a coordinate on the enemy radar."
                    : "Waiting for your fleet..."
                );

                placementLabel.setText("FLEET DEPLOYED");

                break;

            case "TURN":

                int turn = Integer.parseInt(parts[1]);

                myTurn = turn == playerNumber;

                updateStatus();

                infoLabel.setText(
                    myTurn
                    ? "Your turn. Select an enemy coordinate."
                    : "Opponent is preparing an attack..."
                );

                updateBoardButtons();
                break;

            case "RESULT":

                int attacker = Integer.parseInt(parts[1]);
                int row = Integer.parseInt(parts[2]);
                int col = Integer.parseInt(parts[3]);

                String result = parts[4];

                if (attacker == playerNumber) {

                    enemyCells[row][col].setText(result.equals("HIT") ? "HIT" : "MISS");
                    enemyCells[row][col].setFont(new Font("Segoe UI", Font.BOLD, 10));

                    enemyCells[row][col].setForeground(
                        result.equals("HIT") ? ORANGE : CYAN
                    );

                    enemyCells[row][col].setBackground(
                        result.equals("HIT") ? HIT_BG : MISS_BG
                    );

                    infoLabel.setText(
                        result.equals("HIT")
                        ? "DIRECT HIT! Enemy vessel located."
                        : "WATER IMPACT. No enemy vessel found."
                    );

                } else {

                    ownCells[row][col].setText(result.equals("HIT") ? "HIT" : "MISS");
                    ownCells[row][col].setFont(new Font("Segoe UI", Font.BOLD, 10));

                    ownCells[row][col].setForeground(
                        result.equals("HIT") ? ORANGE : CYAN
                    );

                    ownCells[row][col].setBackground(
                        result.equals("HIT") ? HIT_BG : MISS_BG
                    );

                    infoLabel.setText(
                        result.equals("HIT")
                        ? "WARNING! Your fleet has been hit."
                        : "Opponent fired into the water."
                    );
                }

                break;

            case "SUNK":

                if (parts.length >= 4) {

                    int sunkAttacker = Integer.parseInt(parts[1]);
                    String shipName = parts[2];

                    if (sunkAttacker == playerNumber) {

                        infoLabel.setText(
                            "You destroyed the enemy " + shipName + "!"
                        );

                        JOptionPane.showMessageDialog(
                            frame,
                            "You destroyed the enemy " + shipName + "!",
                            "ENEMY SHIP DESTROYED",
                            JOptionPane.INFORMATION_MESSAGE
                        );

                    } else {

                        infoLabel.setText(
                            "Your " + shipName + " has been destroyed!"
                        );

                        JOptionPane.showMessageDialog(
                            frame,
                            "Your " + shipName + " has been destroyed!",
                            "YOUR SHIP SUNK",
                            JOptionPane.WARNING_MESSAGE
                        );
                    }
                }

                break;

            case "WIN":

                gameOver = true;
                myTurn = false;
                disableBoard();

                int winner = Integer.parseInt(parts[1]);

                boolean playerWon = winner == playerNumber;

                statusLabel.setText(
                    playerWon ? "VICTORY!" : "DEFEAT!"
                );

                String[] options = {
                    "PLAY AGAIN",
                    "EXIT TO MENU"
                };

                int choice = JOptionPane.showOptionDialog(
                    frame,
                    playerWon
                        ? "Congratulations! You won the battle.\nWould you like another match?"
                        : "Your fleet has been destroyed.\nWould you like to play another match?",
                    "MISSION COMPLETE",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.INFORMATION_MESSAGE,
                    null,
                    options,
                    options[0]
                );

                if (choice == 0) {

                    output.println("REMATCH|YES");

                    statusLabel.setText("REMATCH REQUESTED");
                    infoLabel.setText(
                        "Waiting for your opponent to accept..."
                    );

                    placementLabel.setText("WAITING FOR REMATCH");

                } else {

                    output.println("REMATCH|NO");

                    statusLabel.setText("EXITING MATCH");
                    infoLabel.setText(
                        "Waiting for the opponent's response..."
                    );

                    placementLabel.setText("ENDING SESSION");
                }

                break;

            case "REMATCH":

                if (parts.length >= 2) {

                    if (parts[1].equals("WAITING")) {

                        statusLabel.setText("REMATCH REQUESTED");

                        infoLabel.setText(
                            "You accepted. Waiting for your opponent..."
                        );

                        placementLabel.setText("WAITING FOR REMATCH");

                    } else if (parts[1].equals("END")) {

                        gameOver = true;
                        disableBoard();

                        statusLabel.setText("SESSION ENDED");

                        JOptionPane.showMessageDialog(
                            frame,
                            "The rematch has been declined.\nReturning to the main screen.",
                            "SESSION ENDED",
                            JOptionPane.INFORMATION_MESSAGE
                        );

                        frame.dispose();
                    }
                }

                break;

            case "NEW_GAME":

                resetForNewMatch();
                break;

            case "ERROR":

                if (parts.length > 1) {
                    infoLabel.setText(parts[1]);
                }

                break;

            case "DISCONNECT":

                gameOver = true;
                myTurn = false;
                disableBoard();

                statusLabel.setText("OPPONENT DISCONNECTED");

                JOptionPane.showMessageDialog(
                    frame,
                    "Your opponent has disconnected.\nThe multiplayer session has ended.\nReturning to the NEXUS menu.",
                    "CONNECTION LOST",
                    JOptionPane.WARNING_MESSAGE
                );
                frame.dispose();

                break;
        }
    }

    // Clears both boards and all local match data for a fresh game.
    private void resetForNewMatch() {

        gameOver = false;
        myTurn = false;

        placementPhase = false;
        placementSubmitted = false;
        fleetReceived = false;

        currentShipIndex = 0;
        horizontal = true;

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {

                fired[r][c] = false;
                ownShips[r][c] = false;

                String coordinate =
                    String.valueOf((char)('A' + r)) + (c + 1);

                enemyCells[r][c].setText(coordinate);
                enemyCells[r][c].setForeground(TEXT);
                enemyCells[r][c].setBackground(WATER_BG);
                enemyCells[r][c].setEnabled(false);

                ownCells[r][c].setText(coordinate);
                ownCells[r][c].setForeground(TEXT);
                ownCells[r][c].setBackground(WATER_BG);
                ownCells[r][c].setEnabled(false);
            }
        }

        rotateButton.setEnabled(false);
        resetButton.setEnabled(false);
        readyButton.setEnabled(false);

        statusLabel.setText("NEW MATCH");
        infoLabel.setText(
            "Both players accepted. Prepare to deploy a new fleet."
        );

        placementLabel.setText("PREPARING NEW BATTLE");
    }

    private void updateStatus() {

        statusLabel.setText(
            myTurn
            ? "PLAYER " + playerNumber + " / YOUR TURN"
            : "PLAYER " + playerNumber + " / OPPONENT'S TURN"
        );
    }

    private void updateBoardButtons() {

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {

                enemyCells[r][c].setEnabled(
                    myTurn && !fired[r][c] && !gameOver
                );
            }
        }
    }

    private void disableBoard() {

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {

                enemyCells[r][c].setEnabled(false);
                ownCells[r][c].setEnabled(false);
            }
        }

        if (rotateButton != null) rotateButton.setEnabled(false);
        if (resetButton != null) resetButton.setEnabled(false);
        if (readyButton != null) readyButton.setEnabled(false);
    }
}
