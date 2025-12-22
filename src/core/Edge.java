package core;

public class Edge implements Comparable<Edge> {
    // indices of rooms in the rooms list
    int a, b;
    // weight (distance)
    double w;

    Edge(int a, int b, double w) {
        this.a = a;
        this.b = b;
        this.w = w;
    }

    public int compareTo(Edge other) {
        return Double.compare(this.w, other.w);
    }
}
