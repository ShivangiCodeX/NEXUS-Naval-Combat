
package network;

import java.io.*;
import java.net.*;
import java.util.*;

public class NetworkGameServer {

    private static final int PORT = 5000;
    private static final int SIZE = 10;

    private final int[] shipLengths = {5, 4, 3, 3, 2};
    private final Player[] players = new Player[2];

    private final boolean[][][] ships = new boolean[2][SIZE][SIZE];
    private final boolean[][][] shots = new boolean[2][SIZE][SIZE];
    private final int[][][] shipIds = new int[2][SIZE][SIZE];

    private final int[][] remainingShipCells = new int[2][5];
    private final String[][] shipNames = new String[2][5];
    private final boolean[][] shipSunk = new boolean[2][5];

    private final int[] remainingShips = {17, 17};

    private int currentPlayer = 0;

    public static void main(String[] args) {
        new NetworkGameServer().start();
    }

    public void start() {

        System.out.println("NEXUS MULTIPLAYER SERVER");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            System.out.println("Server started on port " + PORT);
            System.out.println("Waiting for players...");

            for (int i = 0; i < 2; i++) {

                Socket socket = serverSocket.accept();
                players[i] = new Player(socket);

                players[i].send("WELCOME|" + (i + 1));

                System.out.println("Player " + (i + 1) + " connected!");
            }

            int matchNumber = 1;

            while (true) {

                System.out.println("\n========== MATCH " + matchNumber + " ==========");

                resetMatch();

                if (!receivePlayerFleets()) {
                    break;
                }

                sendFleets();

                broadcast("START|GAME");
                broadcast("TURN|1");

                System.out.println("MATCH " + matchNumber + " STARTED!");

                boolean completed = playGame();

                if (!completed) {
                    break;
                }

                System.out.println("Waiting for rematch decisions...");

                if (!awaitRematch()) {
                    break;
                }

                matchNumber++;
            }

        } catch (IOException e) {

            System.out.println("Server error: " + e.getMessage());

        } finally {

            closePlayers();
            System.out.println("NEXUS server stopped.");
        }
    }

    // Clears all match-specific information before a new game.
    private void resetMatch() {

        currentPlayer = 0;

        for (int player = 0; player < 2; player++) {

            remainingShips[player] = 17;

            Arrays.fill(remainingShipCells[player], 0);
            Arrays.fill(shipNames[player], null);
            Arrays.fill(shipSunk[player], false);

            for (int row = 0; row < SIZE; row++) {

                Arrays.fill(ships[player][row], false);
                Arrays.fill(shots[player][row], false);
                Arrays.fill(shipIds[player][row], -1);
            }
        }
    }

    // Receives and validates both players' manually placed fleets.
    private boolean receivePlayerFleets() throws IOException {

        for (int player = 0; player < 2; player++) {

            players[player].send("PLACE_SHIPS|5,4,3,3,2");

            System.out.println(
                "Waiting for Player " + (player + 1) + " to place ships..."
            );

            while (true) {

                String message = players[player].input.readLine();

                if (message == null) {
                    broadcast("DISCONNECT|" + (player + 1));
                    System.out.println("Player " + (player + 1) + " disconnected.");
                    return false;
                }

                String[] parts = message.split("\\|", -1);

                if (parts.length != 2 ||
                    !parts[0].equals("PLACE") ||
                    !isValidFleet(parts[1])) {

                    players[player].send(
                        "PLACE_ERROR|Invalid fleet. Place ships of lengths 5, 4, 3, 3 and 2 in straight lines."
                    );
                    continue;
                }

                for (int row = 0; row < SIZE; row++) {
                    for (int col = 0; col < SIZE; col++) {

                        int index = row * SIZE + col;

                        ships[player][row][col] =
                            parts[1].charAt(index) == '1';
                    }
                }

                assignShipTracking(player, parts[1]);

                players[player].send("PLACE_OK");

                System.out.println(
                    "Player " + (player + 1) + " fleet accepted!"
                );

                break;
            }
        }

        System.out.println("Both fleets accepted!");
        return true;
    }

    // Finds each connected ship and gives it an individual ID.
    private void assignShipTracking(int player, String layout) {

        for (int row = 0; row < SIZE; row++) {
            Arrays.fill(shipIds[player][row], -1);
        }

        boolean[][] visited = new boolean[SIZE][SIZE];

        int nextShipId = 0;
        int threeCellShipCount = 0;

        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {

                int index = row * SIZE + col;

                if (layout.charAt(index) != '1' || visited[row][col]) {
                    continue;
                }

                Queue<int[]> queue = new LinkedList<>();
                List<int[]> component = new ArrayList<>();

                queue.add(new int[]{row, col});
                visited[row][col] = true;

                while (!queue.isEmpty()) {

                    int[] cell = queue.remove();

                    int r = cell[0];
                    int c = cell[1];

                    component.add(cell);

                    int[][] directions = {
                        {-1, 0}, {1, 0}, {0, -1}, {0, 1}
                    };

                    for (int[] direction : directions) {

                        int nr = r + direction[0];
                        int nc = c + direction[1];

                        if (nr >= 0 && nr < SIZE &&
                            nc >= 0 && nc < SIZE &&
                            !visited[nr][nc] &&
                            layout.charAt(nr * SIZE + nc) == '1') {

                            visited[nr][nc] = true;
                            queue.add(new int[]{nr, nc});
                        }
                    }
                }

                int shipId = nextShipId++;
                int length = component.size();

                String name;

                if (length == 5) {
                    name = "Carrier";
                } else if (length == 4) {
                    name = "Battleship";
                } else if (length == 3) {
                    name = threeCellShipCount == 0
                        ? "Cruiser" : "Submarine";
                    threeCellShipCount++;
                } else if (length == 2) {
                    name = "Destroyer";
                } else {
                    name = "Unknown Ship";
                }

                shipNames[player][shipId] = name;
                remainingShipCells[player][shipId] = length;

                for (int[] cell : component) {
                    shipIds[player][cell[0]][cell[1]] = shipId;
                }

                System.out.println(
                    "Player " + (player + 1)
                    + " ship registered: " + name
                    + " (" + length + " cells)"
                );
            }
        }
    }

    // Validates the number, lengths and shapes of the submitted ships.
    private boolean isValidFleet(String layout) {

        if (layout.length() != SIZE * SIZE) {
            return false;
        }

        for (int i = 0; i < layout.length(); i++) {
            if (layout.charAt(i) != '0' && layout.charAt(i) != '1') {
                return false;
            }
        }

        boolean[][] visited = new boolean[SIZE][SIZE];
        List<Integer> foundShipLengths = new ArrayList<>();

        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {

                int index = row * SIZE + col;

                if (layout.charAt(index) == '1' && !visited[row][col]) {

                    List<int[]> component = new ArrayList<>();
                    Queue<int[]> queue = new LinkedList<>();

                    queue.add(new int[]{row, col});
                    visited[row][col] = true;

                    while (!queue.isEmpty()) {

                        int[] cell = queue.remove();

                        int r = cell[0];
                        int c = cell[1];

                        component.add(cell);

                        int[][] directions = {
                            {-1, 0}, {1, 0}, {0, -1}, {0, 1}
                        };

                        for (int[] direction : directions) {

                            int nr = r + direction[0];
                            int nc = c + direction[1];

                            if (nr >= 0 && nr < SIZE &&
                                nc >= 0 && nc < SIZE &&
                                !visited[nr][nc] &&
                                layout.charAt(nr * SIZE + nc) == '1') {

                                visited[nr][nc] = true;
                                queue.add(new int[]{nr, nc});
                            }
                        }
                    }

                    int minRow = SIZE;
                    int maxRow = -1;
                    int minCol = SIZE;
                    int maxCol = -1;

                    for (int[] cell : component) {

                        minRow = Math.min(minRow, cell[0]);
                        maxRow = Math.max(maxRow, cell[0]);
                        minCol = Math.min(minCol, cell[1]);
                        maxCol = Math.max(maxCol, cell[1]);
                    }

                    boolean horizontal = minRow == maxRow;
                    boolean vertical = minCol == maxCol;

                    if (!horizontal && !vertical) {
                        return false;
                    }

                    int length = component.size();

                    int straightLength = horizontal
                        ? maxCol - minCol + 1
                        : maxRow - minRow + 1;

                    if (length != straightLength) {
                        return false;
                    }

                    foundShipLengths.add(length);
                }
            }
        }

        if (foundShipLengths.size() != shipLengths.length) {
            return false;
        }

        Collections.sort(foundShipLengths);

        int[] expected = shipLengths.clone();
        Arrays.sort(expected);

        for (int i = 0; i < expected.length; i++) {
            if (foundShipLengths.get(i) != expected[i]) {
                return false;
            }
        }

        return true;
    }

    // Sends each player their own ship layout.
    private void sendFleets() {

        for (int player = 0; player < 2; player++) {

            StringBuilder fleetData = new StringBuilder();

            for (int row = 0; row < SIZE; row++) {
                for (int col = 0; col < SIZE; col++) {
                    fleetData.append(ships[player][row][col] ? '1' : '0');
                }
            }

            players[player].send("FLEET|" + fleetData);
        }
    }

    // Runs the current match. Returns false if a player disconnects.
    private boolean playGame() throws IOException {

        while (true) {

            Player active = players[currentPlayer];

            String message = active.input.readLine();

            if (message == null) {
                broadcast("DISCONNECT|" + (currentPlayer + 1));
                System.out.println("A player disconnected.");
                return false;
            }

            String[] parts = message.split("\\|");

            if (parts.length != 3 || !parts[0].equals("FIRE")) {
                active.send("ERROR|Use FIRE|row|column");
                continue;
            }

            try {

                int row = Integer.parseInt(parts[1]);
                int col = Integer.parseInt(parts[2]);

                if (row < 0 || row >= SIZE || col < 0 || col >= SIZE) {
                    active.send("ERROR|Invalid coordinates");
                    continue;
                }

                int attacker = currentPlayer;
                int defender = 1 - attacker;

                if (shots[defender][row][col]) {
                    active.send("ERROR|Coordinate already attacked");
                    continue;
                }

                shots[defender][row][col] = true;

                boolean hit = ships[defender][row][col];

                if (hit) {
                    remainingShips[defender]--;
                }

                String result = hit ? "HIT" : "MISS";

                System.out.println(
                    "Player " + (attacker + 1)
                    + " attacked " + (char)('A' + row) + (col + 1)
                    + " : " + result
                );

                broadcast(
                    "RESULT|" + (attacker + 1)
                    + "|" + row + "|" + col + "|" + result
                );

                if (hit) {

                    int shipId = shipIds[defender][row][col];

                    if (shipId >= 0 && !shipSunk[defender][shipId]) {

                        remainingShipCells[defender][shipId]--;

                        if (remainingShipCells[defender][shipId] == 0) {

                            shipSunk[defender][shipId] = true;

                            String sunkName = shipNames[defender][shipId];

                            broadcast(
                                "SUNK|" + (attacker + 1)
                                + "|" + sunkName
                                + "|" + (defender + 1)
                            );

                            System.out.println(
                                "Player " + (attacker + 1)
                                + " destroyed Player " + (defender + 1)
                                + "'s " + sunkName + "!"
                            );
                        }
                    }
                }

                if (remainingShips[defender] == 0) {

                    broadcast("WIN|" + (attacker + 1));

                    System.out.println(
                        "PLAYER " + (attacker + 1) + " WINS!"
                    );

                    return true;
                }

                currentPlayer = defender;
                broadcast("TURN|" + (currentPlayer + 1));

            } catch (NumberFormatException e) {
                active.send("ERROR|Coordinates must be numbers");
            }
        }
    }

    // Waits for both players to accept a rematch.
    private boolean awaitRematch() throws IOException {

        for (int i = 0; i < 2; i++) {

            while (true) {

                String message = players[i].input.readLine();

                if (message == null) {

                    broadcast("DISCONNECT|" + (i + 1));

                    System.out.println(
                        "Player " + (i + 1) + " disconnected during rematch."
                    );

                    return false;
                }

                String[] parts = message.split("\\|");

                if (parts.length == 2 && parts[0].equals("REMATCH")) {

                    if (parts[1].equals("YES")) {

                        players[i].send("REMATCH|WAITING");

                        System.out.println(
                            "Player " + (i + 1) + " accepted the rematch."
                        );

                        break;

                    } else if (parts[1].equals("NO")) {

                        broadcast("REMATCH|END");

                        System.out.println(
                            "Player " + (i + 1) + " declined the rematch."
                        );

                        return false;
                    }
                }

                players[i].send("ERROR|Invalid rematch response");
            }
        }

        // Both players accepted. Start a completely fresh match.
        broadcast("NEW_GAME");

        System.out.println("Both players accepted. Starting a new match!");

        return true;
    }

    private void broadcast(String message) {

        for (Player player : players) {
            if (player != null) {
                player.send(message);
            }
        }
    }

    private void closePlayers() {

        for (Player player : players) {
            if (player != null) {
                try {
                    player.socket.close();
                } catch (IOException ignored) {}
            }
        }
    }

    private static class Player {

        private final Socket socket;
        private final BufferedReader input;
        private final PrintWriter output;

        Player(Socket socket) throws IOException {

            this.socket = socket;

            input = new BufferedReader(
                new InputStreamReader(socket.getInputStream())
            );

            output = new PrintWriter(
                socket.getOutputStream(), true
            );
        }

        void send(String message) {
            output.println(message);
        }
    }
}
