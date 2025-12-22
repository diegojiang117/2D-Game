package core;

import edu.princeton.cs.algs4.StdDraw;
import edu.princeton.cs.algs4.In;
import edu.princeton.cs.algs4.Out;
import tileengine.TERenderer;
import tileengine.TETile;

import java.awt.Font;
import java.awt.Color;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Main {
    // World stuff
    public static final int WIDTH = World.WIDTH;
    public static final int HEIGHT = World.HEIGHT;
    private static TETile[][] world;
    private static boolean showPaths = false;

    // NPC stuff
    private static final int MIN_NPC_DISTANCE = 5;
    private static final int NPC_SPAWN_INTERVAL = 10; // spawn NPC every 10 avatar moves
    private static final int MAX_NPCS = 3;
    private static List<int[]> npcs = new ArrayList<>();
    private static int moveCount = 0;
    private static Random npcRandom = new Random();

    // Saving + loading
    private static final String SAVE_FILE = "save.txt";
    private static StringBuilder inputHistory = new StringBuilder();

    // Avatar
    private static int avatarX;
    private static int avatarY;

    // Coin
    private static int coinsRemaining;

    // Game end signals
    private static boolean gameEnded = false;
    private static boolean playerWon = false;

    // Quit while in game
    private static boolean awaitingQuit = false;

    public static void main(String[] args) {
        while (true) {
            mainMenu();
        }
    }

    public static void mainMenu() {
        StdDraw.setCanvasSize(WIDTH * 16, HEIGHT * 16);
        StdDraw.setXscale(0, WIDTH);
        StdDraw.setYscale(0, HEIGHT);
        StdDraw.enableDoubleBuffering();

        StdDraw.clear(StdDraw.BLACK);
        StdDraw.setPenColor(StdDraw.WHITE);
        StdDraw.setFont(new Font("Monaco", Font.PLAIN, 48));
        StdDraw.text(WIDTH / 2.0, HEIGHT - 6.0, "CS61B: BYOW");
        StdDraw.text(WIDTH / 2.0, HEIGHT / 2.0 + 5.0, "(N) New Game");
        StdDraw.text(WIDTH / 2.0, HEIGHT / 2.0, "(L) Load Game");
        StdDraw.text(WIDTH / 2.0, HEIGHT / 2.0 - 5.0, "(Q) Quit Game");
        StdDraw.show();

        while (true) {
            if (!StdDraw.hasNextKeyTyped()) {
                continue;
            }
            char c = StdDraw.nextKeyTyped();
            c = Character.toUpperCase(c);
            if (c == 'N') {
                inputHistory = new StringBuilder();
                inputHistory.append('N');
                newGame();
                return;
            } else if (c == 'L') {
                loadGame();
                return;
            } else if (c == 'Q') {
                System.exit(0);
            }
        }
    }

    public static void newGame() {
        StringBuilder seed = new StringBuilder();
        StdDraw.clear(StdDraw.BLACK);
        StdDraw.setPenColor(StdDraw.WHITE);
        StdDraw.setFont(new Font("Monaco", Font.PLAIN, 48));
        StdDraw.text(WIDTH / 2.0, HEIGHT - 6.0, "CS61B: BYOW");
        StdDraw.text(WIDTH / 2.0, HEIGHT / 2.0, "Enter seed followed by S");
        StdDraw.show();

        while (true) {
            if (!StdDraw.hasNextKeyTyped()) {
                continue;
            }
            char c = StdDraw.nextKeyTyped();
            if (Character.isDigit(c)) {
                seed.append(c);
                inputHistory.append(c);
            } else if (c == 'S' || c == 's') {
                if (seed.isEmpty()) {
                    continue;
                }
                inputHistory.append('S');
                break;
            } else {
                continue;
            }

            StdDraw.clear(StdDraw.BLACK);
            StdDraw.setPenColor(StdDraw.WHITE);
            StdDraw.setFont(new Font("Monaco", Font.PLAIN, 48));
            StdDraw.text(WIDTH / 2.0, HEIGHT - 6.0, "CS61B: BYOW");
            StdDraw.text(WIDTH / 2.0, HEIGHT / 2.0, "Enter seed followed by S");
            StdDraw.text(WIDTH / 2.0, HEIGHT / 2.0 - 5.0, seed.toString());
            StdDraw.show();
        }
        long finalSeed = Long.parseLong(seed.toString());
        startGameFromSeed(finalSeed);
        TERenderer ter = new TERenderer();
        ter.initialize(WIDTH, HEIGHT);
        runGameLoop(ter);
    }

    private static void loadGame() {
        String history = loadHistoryFromFile();
        if (history == null || history.isEmpty()) {
            StdDraw.clear(Color.BLACK);
            StdDraw.setPenColor(Color.WHITE);
            StdDraw.setFont(new Font("Monaco", Font.PLAIN, 36));
            StdDraw.text(WIDTH / 2.0, HEIGHT / 2.0, "No saved game found.");
            StdDraw.show();
            StdDraw.pause(1500);
            return;
        }

        inputHistory = new StringBuilder(history);
        replayHistory(history);
        TERenderer ter = new TERenderer();
        ter.initialize(WIDTH, HEIGHT);
        runGameLoop(ter);
    }

    private static void startGameFromSeed(long seed) {
        World worldGeneration = new World(seed);
        world = worldGeneration.getWorld();

        moveCount = 0;
        npcs.clear();
        npcRandom = new Random(seed + 1);

        placeAvatar();
        initCoinCount();

        gameEnded = false;
        playerWon = false;
        showPaths = false;
        awaitingQuit = false;
    }

    private static void runGameLoop(TERenderer ter) {
        awaitingQuit = false;

        while (true) {
            boolean avatarMoved = false;
            while (StdDraw.hasNextKeyTyped()) {
                char character = StdDraw.nextKeyTyped();

                if (awaitingQuit) {
                    if (character == 'q' || character == 'Q') {
                        saveHistoryToFile();
                        System.exit(0);
                    } else {
                        awaitingQuit = false;
                        continue;
                    }
                }

                if (character == ':') {
                    awaitingQuit = true;
                    continue;
                }

                char c = Character.toUpperCase(character);
                if (c == 'W' || c == 'A' || c == 'S' || c == 'D' || c == 'P') {
                    inputHistory.append(c);
                }

                if (c == 'W') {
                    avatarMoved |= moveAvatar(0, +1);
                } else if (c == 'S') {
                    avatarMoved |= moveAvatar(0, -1);
                } else if (c == 'A') {
                    avatarMoved |= moveAvatar(-1, 0);
                } else if (c == 'D') {
                    avatarMoved |= moveAvatar(+1, 0);
                } else if (c == 'P') {
                    showPaths = !showPaths;
                } else if (c == 'Q') {
                }
            }

            if (avatarMoved) {
                moveCount++;

                if (moveCount % NPC_SPAWN_INTERVAL == 0) {
                    spawnNPC();
                }
                if (moveCount % 2 == 0) {
                    moveNPCs();
                }
            }

            if (gameEnded) {
                if (playerWon) {
                    winGame();
                } else {
                    gameOver();
                }
                return;
            }

            ter.renderFrame(world);
            drawHUD();
            StdDraw.show();
            StdDraw.pause(50);
        }
    }

    private static void initCoinCount() {
        int count = 0;
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (world[x][y].equals(tileengine.Tileset.COIN)) {
                    count++;
                }
            }
        }
        coinsRemaining = count;
    }

    private static void drawHUD() {
        double hudY = HEIGHT - 1.0;
        StdDraw.setPenColor(Color.BLACK);
        StdDraw.filledRectangle(WIDTH / 2.0, hudY, WIDTH / 2.0, 1.0);

        double mx = StdDraw.mouseX();
        double my = StdDraw.mouseY();
        int tx = (int) mx;
        int ty = (int) my;
        String desc = "";

        if (tx >= 0 && tx < WIDTH && ty >= 0 && ty < HEIGHT && world != null) {
            TETile tile = world[tx][ty];
            if (tile != null) {
                desc = tile.description();
            }
        }

        StdDraw.setPenColor(Color.WHITE);
        StdDraw.setFont(new Font("Monaco", Font.PLAIN, 18));
        StdDraw.textLeft(1.0, hudY, desc);

        String pathStatus = showPaths ? "ON" : "OFF";
        String status = "NPCs: " + npcs.size() + "   Coins: " + coinsRemaining + "    Path:" + pathStatus;
        StdDraw.textRight(WIDTH - 1.0, hudY, status);
    }

    private static void placeAvatar() {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (world[x][y].equals(tileengine.Tileset.FLOOR)) {
                    avatarX = x;
                    avatarY = y;
                    world[avatarX][avatarY] = tileengine.Tileset.AVATAR;
                    return;
                }
            }
        }
    }

    private static boolean moveAvatar(int dx, int dy) {
        int nx = avatarX + dx;
        int ny = avatarY + dy;

        if (nx < 0 || nx >= WIDTH || ny < 0 || ny >= HEIGHT) {
            return false;
        }
        if (world[nx][ny].equals(tileengine.Tileset.WALL)) {
            return false;
        }

        if (world[nx][ny].equals(tileengine.Tileset.MONSTER)) {
            playerWon = false;
            gameEnded = true;
            return false;
        }

        boolean collectedCoin = world[nx][ny].equals(tileengine.Tileset.COIN);

        world[avatarX][avatarY] = tileengine.Tileset.FLOOR;
        avatarX = nx;
        avatarY = ny;
        world[avatarX][avatarY] = tileengine.Tileset.AVATAR;

        if (collectedCoin) {
            coinsRemaining -= 1;
            if (coinsRemaining <= 0) {
                playerWon = true;
                gameEnded = true;
            }
        }

        return true;
    }

    private static void gameOver() {
        clearSaveFile();
        StdDraw.clear(Color.BLACK);
        StdDraw.setPenColor(Color.WHITE);
        StdDraw.setFont(new Font("Monaco", Font.PLAIN, 36));
        StdDraw.text(WIDTH / 2.0, HEIGHT / 2.0, "Game Over. Better luck next time!");
        StdDraw.show();
        StdDraw.pause(2000);
    }

    private static void winGame() {
        clearSaveFile();
        StdDraw.clear(Color.BLACK);
        StdDraw.setPenColor(Color.WHITE);
        StdDraw.setFont(new Font("Monaco", Font.PLAIN, 36));
        StdDraw.text(WIDTH / 2.0, HEIGHT / 2.0, "You collected all coins! You win! :D");
        StdDraw.show();
        StdDraw.pause(2500);
    }

    // only used for spawning NPCs
    private static int manhattan(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2);
    }

    // BFS kinda
    private static void moveNPCs() {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (world[x][y].equals(tileengine.Tileset.PATH)) {
                    world[x][y] = tileengine.Tileset.FLOOR;
                }
            }
        }

        List<int[]> newPositions = new ArrayList<>();

        for (int[] npc : npcs) {
            int npcX = npc[0];
            int npcY = npc[1];

            int[] next = computeNextStepBFS(npcX, npcY, showPaths);

            if (next == null) {
                newPositions.add(new int[]{npcX, npcY});
                continue;
            }

            int nx = next[0];
            int ny = next[1];

            if (nx == avatarX && ny == avatarY) {
                playerWon = false;
                gameEnded = true;
                return;
            }

            if (!world[npcX][npcY].equals(tileengine.Tileset.AVATAR)) {
                world[npcX][npcY] = tileengine.Tileset.FLOOR;
            }

            if (!world[nx][ny].equals(tileengine.Tileset.AVATAR)) {
                world[nx][ny] = tileengine.Tileset.MONSTER;
            }

            newPositions.add(new int[]{nx, ny});
        }
        npcs = newPositions;
    }

    private static int[] computeNextStepBFS(int startX, int startY, boolean drawPath) {
        boolean[][] visitedLocal = new boolean[WIDTH][HEIGHT];
        int[][] prevXLocal = new int[WIDTH][HEIGHT];
        int[][] prevYLocal = new int[WIDTH][HEIGHT];

        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                prevXLocal[x][y] = -1;
                prevYLocal[x][y] = -1;
            }
        }

        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{startX, startY});
        visitedLocal[startX][startY] = true;

        int[][] dirs = {{1,0}, {-1,0}, {0,1}, {0,-1}};
        boolean found = false;

        while (!q.isEmpty()) {
            int[] cur = q.removeFirst();
            int cx = cur[0];
            int cy = cur[1];

            if (cx == avatarX && cy == avatarY) {
                found = true;
                break;
            }

            for (int[] d : dirs) {
                int nx = cx + d[0];
                int ny = cy + d[1];

                boolean steppingOnAvatar = (nx == avatarX && ny == avatarY);
                if (!steppingOnAvatar && !isWalkableForNPC(nx, ny)) continue;
                if (nx < 0 || nx >= WIDTH || ny < 0 || ny >= HEIGHT) continue;
                if (visitedLocal[nx][ny]) continue;

                visitedLocal[nx][ny] = true;
                prevXLocal[nx][ny] = cx;
                prevYLocal[nx][ny] = cy;
                q.add(new int[]{nx, ny});
            }
        }

        if (!found) return null;

        int px = avatarX;
        int py = avatarY;

        if (drawPath && showPaths) {
            int tx = px;
            int ty = py;
            while (!(tx == startX && ty == startY)) {
                int sx = prevXLocal[tx][ty];
                int sy = prevYLocal[tx][ty];
                if (sx == -1 && sy == -1) {
                    break;
                }
                if (!(tx == avatarX && ty == avatarY)
                        && world[tx][ty].equals(tileengine.Tileset.FLOOR)) {
                    world[tx][ty] = tileengine.Tileset.PATH;
                }
                tx = sx;
                ty = sy;
            }
        }

        px = avatarX;
        py = avatarY;
        while (!(px == startX && py == startY)) {
            int tx = prevXLocal[px][py];
            int ty = prevYLocal[px][py];
            if (tx == -1 && ty == -1) {
                return null;
            }
            if (tx == startX && ty == startY) {
                return new int[]{px, py};
            }
            px = tx;
            py = ty;
        }
        return null;
    }

    private static void spawnNPC() {
        if (npcs.size() >= MAX_NPCS) {
            return;
        }

        int attempts = 0;
        while (attempts < 100) {
            attempts++;
            int x = npcRandom.nextInt(WIDTH);
            int y = npcRandom.nextInt(HEIGHT);

            if (!world[x][y].equals(tileengine.Tileset.FLOOR)) continue;
            if (manhattan(x, y, avatarX, avatarY) < MIN_NPC_DISTANCE) continue;

            boolean occupied = false;
            for (int[] pos : npcs) {
                if (pos[0] == x && pos[1] == y) {
                    occupied = true;
                    break;
                }
            }
            if (occupied) continue;

            world[x][y] = tileengine.Tileset.MONSTER;
            npcs.add(new int[]{x, y});
            break;
        }
    }

    private static boolean isWalkableForNPC(int x, int y) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT) {
            return false;
        }
        TETile t = world[x][y];
        if (t.equals(tileengine.Tileset.WALL)) {
            return false;
        }
        if (t.equals(tileengine.Tileset.MONSTER)) {
            return false;
        }
        if (t.equals(tileengine.Tileset.COIN)) {
            return false;
        }
        return true;
    }

    private static void saveHistoryToFile() {
        Out out = new Out(SAVE_FILE);
        out.println(inputHistory.toString());
        out.close();
    }

    private static String loadHistoryFromFile() {
        File f = new File(SAVE_FILE);
        if (!f.exists()) {
            return null;
        }
        In in = new In(f);
        String line = in.readLine();
        in.close();
        return line;
    }

    private static void clearSaveFile() {
        Out out = new Out(SAVE_FILE);
        out.println("");
        out.close();
    }

    /**
     * Rebuild the game by replaying a history string like "N12345SWWAD".
     * Does not draw anything; just sets world, avatar, NPCs, coins, etc.
     */
    private static void replayHistory(String history) {
        int i = 0;
        if (history.length() == 0) {
            return;
        }

        char first = Character.toUpperCase(history.charAt(i++));
        if (first != 'N') {
            throw new IllegalArgumentException("History must start with N");
        }

        // Read seed digits until 'S'
        StringBuilder seedStr = new StringBuilder();
        while (i < history.length()) {
            char c = history.charAt(i++);
            if (c == 'S' || c == 's') {
                break;
            }
            seedStr.append(c);
        }
        long seed = Long.parseLong(seedStr.toString());

        // Initialize world from seed
        startGameFromSeed(seed);

        // Replay remaining commands
        while (i < history.length()) {
            char cmd = Character.toUpperCase(history.charAt(i++));
            applyCommandFromHistory(cmd);
            if (gameEnded) {
                break;
            }
        }
    }

    /**
     * Apply a single command as if it were typed interactively.
     * Used during history replay.
     */
    private static void applyCommandFromHistory(char c) {
        boolean moved = false;

        if (c == 'W') {
            moved = moveAvatar(0, +1);
        } else if (c == 'S') {
            moved = moveAvatar(0, -1);
        } else if (c == 'A') {
            moved = moveAvatar(-1, 0);
        } else if (c == 'D') {
            moved = moveAvatar(+1, 0);
        } else if (c == 'P') {
            showPaths = !showPaths;
        }

        if (moved) {
            moveCount++;
            if (moveCount % NPC_SPAWN_INTERVAL == 0) {
                spawnNPC();
            }
            if (moveCount % 2 == 0) {
                moveNPCs();
            }
        }
    }
}
