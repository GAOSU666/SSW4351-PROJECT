
package net.footy.client;  // this is the package name for the client-side code of the football game application

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;

public class ClientMain extends Application {

private static String host = "localhost";
private static int port = 5556;

// Interval between player input updates in milliseconds.
private static final int INPUT_INTERVAL_MS = 50;
    
    private final InputModel input1 = new InputModel();
    private final InputModel input2 = new InputModel();

    private BufferedWriter out1;
    private BufferedWriter out2;

    private GameView view = new GameView();

    @Override
    public void start(Stage stage) {

        Scene scene = view.createScene();

        stage.setTitle("JavaFX Football — Local 2 Players");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();

        // Player 1: WASD + SPACE
        // Player 2: Arrow Keys + ENTER

        scene.setOnKeyPressed(e -> {
            KeyCode key = e.getCode();

            switch (key) {
                case W -> input1.up = true;
                case S -> input1.down = true;
                case A -> input1.left = true;
                case D -> input1.right = true;
                case SPACE -> input1.kick = true;

                case UP -> input2.up = true;
                case DOWN -> input2.down = true;
                case LEFT -> input2.left = true;
                case RIGHT -> input2.right = true;
                case ENTER -> input2.kick = true;

                default -> {}
            }
        });

        scene.setOnKeyReleased(e -> {
            KeyCode key = e.getCode();

            switch (key) {
                case W -> input1.up = false;
                case S -> input1.down = false;
                case A -> input1.left = false;
                case D -> input1.right = false;
                case SPACE -> input1.kick = false;

                case UP -> input2.up = false;
                case DOWN -> input2.down = false;
                case LEFT -> input2.left = false;
                case RIGHT -> input2.right = false;
                case ENTER -> input2.kick = false;

                default -> {}
            }
        });

        new Thread(() -> connectPlayer(1), "Player1").start();
        new Thread(() -> connectPlayer(2), "Player2").start();

        new Thread(this::inputLoop, "InputLoop").start();
    }

    private void connectPlayer(int id) {

        try {
            Socket socket = new Socket(host, port);
            socket.setTcpNoDelay(true);

            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()));

            BufferedWriter out = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream()));

            if (id == 1) out1 = out;
            else out2 = out;

            String line;

            while ((line = in.readLine()) != null) {

                if (line.startsWith("ASSIGN")) {
                    int player = Integer.parseInt(line.split(" ")[1]);

                    Platform.runLater(() ->
                            view.setAssigned(0));
                    System.out.println("Connected as Player " + player);
                }

                else if (line.startsWith("STATE")) {

                    String[] t = line.trim().split("\\s+");

                    float bx = Float.parseFloat(t[1]);
                    float by = Float.parseFloat(t[2]);
                    float p1x = Float.parseFloat(t[3]);
                    float p1y = Float.parseFloat(t[4]);
                    float p2x = Float.parseFloat(t[5]);
                    float p2y = Float.parseFloat(t[6]);

                    int s1 = Integer.parseInt(t[7]);
                    int s2 = Integer.parseInt(t[8]);

                    Platform.runLater(() ->
                            view.applyState(
                                    bx, by,
                                    p1x, p1y,
                                    p2x, p2y,
                                    s1, s2));
                }

                else if (line.startsWith("FULL")) {
                    System.out.println("Server is full!");
                    break;
                }
            }

        } catch (IOException e) {
            System.out.println("Player " + id + " connection failed.");
            e.printStackTrace();
        }
    }

    private void inputLoop() {

        try {
            while (true) {

                sendInput(out1, input1, 1);
                sendInput(out2, input2, 2);

           Thread.sleep(INPUT_INTERVAL_MS);
            }

        } catch (InterruptedException ignored) {}
    }

    private synchronized void sendInput(
            BufferedWriter out,
            InputModel input,
            int playerId) {

        if (out == null) return;

        try {
            out.write(input.toWire(playerId));
            out.flush();
        } catch (IOException ignored) {}
    }

    @Override
    public void stop() {
        try {
            if (out1 != null) out1.close();
            if (out2 != null) out2.close();
        } catch (IOException ignored) {}
    }

    public static void main(String[] args) {

        if (args.length >= 1) host = args[0];
        if (args.length >= 2) port = Integer.parseInt(args[1]);

        launch(args);
    }
}

