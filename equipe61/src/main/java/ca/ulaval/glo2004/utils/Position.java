package ca.ulaval.glo2004.utils;

public class Position {
    public float position_x;
    public float position_y;

    public Position(float x, float y) {
        this.position_x = x;
        this.position_y = y;
    }

    public float getX() { return position_x; }
    public float getY() { return position_y; }
    public void setX(float x) { this.position_x = x; }
    public void setY(float y) { this.position_y = y; }
}
