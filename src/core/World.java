package core;

import edu.princeton.cs.algs4.WeightedQuickUnionUF;
import tileengine.TETile;
import tileengine.Tileset;
import java.util.*;
import utils.RandomUtils;

public class World {

    // world map size limitation
    public static final int WIDTH = 90;
    public static final int HEIGHT = 50;
    private static final int MAX_ROOMS = 20;

    // individual room size limitation
    private static final int MIN_ROOM_WIDTH = 6;
    private static final int MAX_ROOM_WIDTH = 14;
    private static final int MIN_ROOM_HEIGHT = 6;
    private static final int MAX_ROOM_HEIGHT = 14;

    private static final int HUD_HEIGHT = 4;
    private final TETile[][] world;
    private final Random random;
    private final List<Room> rooms;
    private final List<int[]> coins;

    // constructor
    public World(long seed) {
        this.world = new TETile[WIDTH][HEIGHT];
        this.random = new Random(seed);
        this.rooms = new ArrayList<>();
        this.coins = new ArrayList<>();
        fillWithNothing();
        generateRooms();
        connectRooms();
        buildWalls();
        placeCoins(15);
    }

    // fill all tiles with nothing and change them to walls/floors later
    public void fillWithNothing() {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                world[x][y] = Tileset.NOTHING;
            }
        }
    }

    // return world
    public TETile[][] getWorld() {
        return world;
    }

    public void generateRooms() {
        int attempts = 0;
        while (rooms.size() < MAX_ROOMS && attempts < MAX_ROOMS * 10) {
            attempts++;

            // generate random number between MIN_ROOM_WIDTH and MAX_ROOM_WIDTH for room size generation
            int w = RandomUtils.uniform(random, MIN_ROOM_WIDTH, MAX_ROOM_WIDTH + 1);
            int h = RandomUtils.uniform(random, MIN_ROOM_HEIGHT, MAX_ROOM_HEIGHT + 1);
            int x = RandomUtils.uniform(random, 1, WIDTH - w);
            int y = RandomUtils.uniform(random, 1, HEIGHT - h - HUD_HEIGHT);

            Room candidate = new Room(x, y, w, h);

            boolean overlaps = false;
            for (Room r : rooms) {
                if (candidate.intersects(r)) {
                    overlaps = true;
                    break;
                }
            }

            if (!overlaps) {
                rooms.add(candidate);
                changeToFloor(candidate);
            }
        }
    }

    private void changeToFloor(Room room) {
        for (int x = room.x; x < room.x + room.w; x++) {
            for (int y = room.y; y < room.y + room.h; y++) {
                world[x][y] = Tileset.FLOOR;
            }
        }
    }

    // create all the edges and calculate their weight
    private List<Edge> computeEdges() {
        List<Edge> edges = new ArrayList<>();

        for (int i = 0; i < rooms.size(); i++) {
            Room ri = rooms.get(i);
            int x1 = ri.centerX();
            int y1 = ri.centerY();

            for (int j = i + 1; j < rooms.size(); j++) {
                Room rj = rooms.get(j);
                int x2 = rj.centerX();
                int y2 = rj.centerY();

                double dist = Math.hypot(x1 - x2, y1 - y2);

                edges.add(new Edge(i, j, dist));
            }
        }
        return edges;
    }

    // use WQU so that we only connect unconnected rooms
    private void connectRooms() {
        if (rooms.size() < 2) return;

        List<Edge> edges = computeEdges();
        Collections.sort(edges);
        WeightedQuickUnionUF uf = new WeightedQuickUnionUF(rooms.size());

        for (Edge edge : edges) {
            if (!uf.connected(edge.a, edge.b)) {
                uf.union(edge.a, edge.b);

                // connect the actual hallway between rooms a and b
                connectTwoRooms(rooms.get(edge.a), rooms.get(edge.b));
            }
        }
    }

    private void connectTwoRooms(Room a, Room b) {
        int x1 = a.centerX();
        int y1 = a.centerY();
        int x2 = b.centerX();
        int y2 = b.centerY();

        boolean horizontalFirst = RandomUtils.uniform(random, 0, 2) == 0;

        if (horizontalFirst) {
            addHorizontalHallway(x1, x2, y1);
            addVerticalHallway(y1, y2, x2);
        } else {
            addVerticalHallway(y1, y2, x1);
            addHorizontalHallway(x1, x2, y2);
        }
    }

    private void addHorizontalHallway(int x1, int x2, int y) {
        int start = Math.min(x1, x2);
        int end = Math.max(x1, x2);
        for (int x = start; x <= end; x++) {
            if (inBounds(x, y)) {
                world[x][y] = Tileset.FLOOR;
            }
        }
    }

    private void addVerticalHallway(int y1, int y2, int x) {
        int start = Math.min(y1, y2);
        int end = Math.max(y1, y2);
        for (int y = start; y <= end; y++) {
            if (inBounds(x, y)) {
                world[x][y] = Tileset.FLOOR;
            }
        }
    }

    // turn tiles next to floor into wall
    private void buildWalls() {
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (world[x][y] == Tileset.NOTHING && touchesFloor(x, y)) {
                    world[x][y] = Tileset.WALL;
                }
            }
        }
    }

    // check if a tile is next to floor
    private boolean touchesFloor(int x, int y) {
        // builds 8 neighboring coordinates
        int[] dx = {-1, 0, 1, -1, 1, -1, 0, 1};
        int[] dy = {1, 1, 1, 0, 0, -1, -1, -1};

        for (int i = 0; i < dx.length; i++) {
            int nx = x + dx[i];
            int ny = y + dy[i];
            if (inBounds(nx, ny) && world[nx][ny] == Tileset.FLOOR) {
                return true;
            }
        }
        return false;
    }

    private boolean inBounds(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    // randomly place coins on floor tiles
    private void placeCoins(int numCoins) {
        int placed = 0;
        int attempts = 0;

        while (placed < numCoins && attempts < numCoins * 20) {
            attempts++;

            int x = RandomUtils.uniform(random, 0, WIDTH);
            int y = RandomUtils.uniform(random, 0, HEIGHT);

            if (world[x][y].equals(Tileset.FLOOR)) {
                if (!world[x][y].equals(Tileset.COIN)) {
                    world[x][y] = Tileset.COIN;
                    coins.add(new int[]{x, y});
                    placed++;
                }
            }
        }
    }
}
