package core;

import java.util.*;

public class Room {
    // bottom left corner
    int x, y;
    // width, height
    int w, h;

    public Room(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public int centerX() {
        return x + w / 2;
    }

    public int centerY() {
        return y + h / 2;
    }

    public boolean intersects(Room other) {
        return this.x - 1 < other.x + other.w && this.x + this.w + 1 > other.x && this.y - 1 < other.y + other.h && this.y + this.h + 1 > other.y;
    }
}

