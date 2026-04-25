package ca.ulaval.glo2004.utils;

public class Dimension {
    public float length;
    public float width;

    public Dimension(float longueur, float largeur) {
        this.length = longueur;
        this.width = largeur;
    }

    public float getLenght() { return length; }
    public float getWidth() { return width; }
    public void setLength(float longueur) { this.length = longueur; }
    public void setWidth(float largeur) { this.width = largeur; }
}
