package ca.ulaval.glo2004.domain;

import ca.ulaval.glo2004.utils.Position;

public class Intersection {

    private int id;
    private Position position;
    private boolean valid = true;

    public Intersection(int id, Position position) {
        this.id = id;
        this.position = position;
    }

    public Intersection(Position position) {
        this(0, position);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = position;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    /**
     * Retourne true si le point (x, y) est proche de l'intersection.
     */
    public boolean containsPoint(int x, int y) {
        if (position == null) {
            return false;
        }

        float dx = x - position.getX();
        float dy = y - position.getY();

        float distanceSquared = dx * dx + dy * dy;
        float radius = 3f; // à ajuster selon ton échelle

        return distanceSquared <= radius * radius;
    }
}
