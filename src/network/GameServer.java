
package network;

import java.io.*;
import java.net.*;

public class GameServer {

    private static final int PORT = 5000;
    private static final int MAX_PLAYERS = 2;

    public static void main(String[] args) {

        System.out.println("NEXUS Game Server");
        System.out.println("Starting server...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            System.out.println("Server started on port " + PORT);
            System.out.println("Waiting for two players...");

            for (int i = 1; i <= MAX_PLAYERS; i++) {
                final int playerNumber = i;

                Socket playerSocket = serverSocket.accept();

                System.out.println(
                    "Player " + i + " connected: "
                    + playerSocket.getInetAddress()
                );

                PrintWriter output = new PrintWriter(
                    playerSocket.getOutputStream(), true
                );

                output.println("WELCOME Player " + i);

                BufferedReader input = new BufferedReader(
                    new InputStreamReader(playerSocket.getInputStream())
                );

                Thread playerThread = new Thread(() -> {
                    try {
                        String message;

                        while ((message = input.readLine()) != null) {
                            System.out.println(
                                "Player " + playerNumber + ": " + message
                            );
                            output.println("SERVER RECEIVED: " + message);
                        }

                    } catch (IOException e) {
                        System.out.println("Player disconnected.");
                    }
                });

                playerThread.start();
            }

            System.out.println("Both players connected!");

        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }
}
