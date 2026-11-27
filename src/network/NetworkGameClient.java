
package network;

import java.io.*;
import java.net.*;
import java.util.Scanner;

public class NetworkGameClient {

    private static volatile boolean myTurn = false;
    private static volatile boolean gameOver = false;

    public static void main(String[] args) {

        try (
            Socket socket = new Socket("localhost", 5000);
            BufferedReader input = new BufferedReader(
                new InputStreamReader(socket.getInputStream())
            );
            PrintWriter output = new PrintWriter(
                socket.getOutputStream(), true
            );
            Scanner scanner = new Scanner(System.in)
        ) {

            String welcome = input.readLine();
            System.out.println(welcome);

            int playerNumber = Integer.parseInt(
                welcome.split("\\|")[1]
            );

            System.out.println("CONNECTED TO NEXUS!");
            System.out.println("You are Player " + playerNumber);

            // A separate thread listens for server updates.
            Thread listener = new Thread(() -> {

                try {
                    String message;

                    while ((message = input.readLine()) != null) {

                        String[] parts = message.split("\\|");

                        switch (parts[0]) {

                            case "START":
                                System.out.println("GAME STARTED!");
                                break;

                            case "TURN":
                                int turn = Integer.parseInt(parts[1]);

                                myTurn = (turn == playerNumber);

                                System.out.println(
                                    myTurn
                                    ? "YOUR TURN! Enter a coordinate."
                                    : "Opponent's turn. Please wait."
                                );
                                break;

                            case "RESULT":
                                int attacker = Integer.parseInt(parts[1]);
                                int row = Integer.parseInt(parts[2]);
                                int col = Integer.parseInt(parts[3]);

                                System.out.println(
                                    "Player " + attacker
                                    + " attacked "
                                    + (char)('A' + row) + (col + 1)
                                    + " : " + parts[4]
                                );
                                break;

                            case "WIN":
                                System.out.println(
                                    "PLAYER " + parts[1] + " WINS!"
                                );
                                gameOver = true;
                                break;

                            case "DISCONNECT":
                                System.out.println(
                                    "Player " + parts[1] + " disconnected."
                                );
                                gameOver = true;
                                break;

                            case "ERROR":
                                System.out.println(
                                    "ERROR: " + parts[1]
                                );
                                break;
                        }
                    }

                } catch (IOException e) {
                    if (!gameOver) {
                        System.out.println("Connection lost.");
                    }
                }
            });

            listener.setDaemon(true);
            listener.start();

            System.out.println("Enter coordinates like A1, B5 or J10.");

            while (!gameOver) {

                String coordinate = scanner.nextLine().trim().toUpperCase();

                if (!coordinate.matches("[A-J](10|[1-9])")) {
                    System.out.println("Invalid coordinate. Try A1 to J10.");
                    continue;
                }

                if (!myTurn) {
                    System.out.println("Please wait for your turn.");
                    continue;
                }

                int row = coordinate.charAt(0) - 'A';
                int col = Integer.parseInt(coordinate.substring(1)) - 1;

                output.println("FIRE|" + row + "|" + col);

                myTurn = false;
            }

        } catch (IOException e) {
            System.out.println(
                "Unable to connect to NEXUS server: " + e.getMessage()
            );
        }
    }
}
