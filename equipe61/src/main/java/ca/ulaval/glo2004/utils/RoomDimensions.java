package ca.ulaval.glo2004.utils;

/**
 * Classe pour encapsuler les dimensions d'une pièce
 */
public class RoomDimensions {
    private float width;
    private float height;

    public RoomDimensions(float width, float height) {
        this.width = width;
        this.height = height;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public void setWidth(float width) {
        this.width = width;
    }

    public void setHeight(float height) {
        this.height = height;
    }
}
