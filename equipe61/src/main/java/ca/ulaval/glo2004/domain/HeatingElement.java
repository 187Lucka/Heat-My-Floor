package ca.ulaval.glo2004.domain;

import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.Position;

public class HeatingElement implements IHeatingElementReadOnly {
    private int id;
    private Dimension dimension;
    private Position position;
    private float rotation; // Angle de rotation en degrés
    
    private boolean anchoredLeft;
    private boolean anchoredRight;
    private boolean anchoredTop;
    private boolean anchoredBottom;
    
    // Nouveau système de placement par mur
    private int wallId = -1; // ID du mur sur lequel l'élément est placé (-1 = non ancré à un mur spécifique)
    private float distanceOnWall = 0; // Distance depuis le début du mur (en pouces)

    public int getId() { return id; }
    public Dimension getDimension() { return dimension; }
    public Position getPosition() { return position; }
    public float getRotation() { return rotation; }
    
    public boolean isAnchoredLeft() { return anchoredLeft; }
    public boolean isAnchoredRight() { return anchoredRight; }
    public boolean isAnchoredTop() { return anchoredTop; }
    public boolean isAnchoredBottom() { return anchoredBottom; }
    
    public int getWallId() { return wallId; }
    public float getDistanceOnWall() { return distanceOnWall; }

    public void setId(int id) { this.id = id; }
    public void setDimension(Dimension dimension) { this.dimension = dimension; }
    public void setPosition(Position position) { this.position = position; }
    public void setRotation(float rotation) { this.rotation = rotation; }
    
    public void setAnchoredLeft(boolean anchored) { this.anchoredLeft = anchored; }
    public void setAnchoredRight(boolean anchored) { this.anchoredRight = anchored; }
    public void setAnchoredTop(boolean anchored) { this.anchoredTop = anchored; }
    public void setAnchoredBottom(boolean anchored) { this.anchoredBottom = anchored; }
    
    public void setWallId(int wallId) { this.wallId = wallId; }
    public void setDistanceOnWall(float distance) { this.distanceOnWall = distance; }
    
    /**
     * Calcule et définit les ancrages en fonction de la position et des dimensions de la pièce
     */
    public void updateAnchors(float roomWidth, float roomHeight) {
        float tolerance = 0.1f;
        
        anchoredLeft = Math.abs(position.getX()) < tolerance;
        anchoredTop = Math.abs(position.getY()) < tolerance;
        anchoredRight = Math.abs((position.getX() + dimension.getWidth()) - roomWidth) < tolerance;
        anchoredBottom = Math.abs((position.getY() + dimension.getLenght()) - roomHeight) < tolerance;
    }
    
    /**
     * Adapte la position et les dimensions lors du redimensionnement de la pièce
     */
    public void adaptToRoomResize(float oldRoomWidth, float oldRoomHeight, float newRoomWidth, float newRoomHeight) {
        float newX = position.getX();
        float newY = position.getY();
        float newWidth = dimension.getWidth();
        float newHeight = dimension.getLenght();
        
        if (anchoredLeft && anchoredRight && anchoredTop && anchoredBottom) {
            newX = 0;
            newY = 0;
            newWidth = newRoomWidth;
            newHeight = newRoomHeight;
        }
        else if (anchoredLeft && anchoredRight && anchoredTop) {
            newX = 0;
            newY = 0;
            newWidth = newRoomWidth;
        }
        else if (anchoredLeft && anchoredRight && anchoredBottom) {
            newX = 0;
            newY = newRoomHeight - dimension.getLenght();
            newWidth = newRoomWidth;
        }
        else if (anchoredLeft && anchoredTop && anchoredBottom) {
            newX = 0;
            newY = 0;
            newHeight = newRoomHeight;
        }
        else if (anchoredRight && anchoredTop && anchoredBottom) {
            newX = newRoomWidth - dimension.getWidth();
            newY = 0;
            newHeight = newRoomHeight;
        }
        else if (anchoredLeft && anchoredRight) {
            newX = 0;
            newWidth = newRoomWidth;
            if (anchoredTop) {
                newY = 0;
            } else if (anchoredBottom) {
                newY = newRoomHeight - dimension.getLenght();
            } else {
                float ratioY = position.getY() / oldRoomHeight;
                newY = ratioY * newRoomHeight;
            }
        }
        else if (anchoredTop && anchoredBottom) {
            newY = 0;
            newHeight = newRoomHeight;
            if (anchoredLeft) {
                newX = 0;
            } else if (anchoredRight) {
                newX = newRoomWidth - dimension.getWidth();
            } else {
                float ratioX = position.getX() / oldRoomWidth;
                newX = ratioX * newRoomWidth;
            }
        }
        else if (anchoredLeft && anchoredTop) {
            newX = 0;
            newY = 0;
        }
        else if (anchoredRight && anchoredTop) {
            newX = newRoomWidth - dimension.getWidth();
            newY = 0;
        }
        else if (anchoredLeft && anchoredBottom) {
            newX = 0;
            newY = newRoomHeight - dimension.getLenght();
        }
        else if (anchoredRight && anchoredBottom) {
            newX = newRoomWidth - dimension.getWidth();
            newY = newRoomHeight - dimension.getLenght();
        }
        else if (anchoredLeft) {
            newX = 0;
            float ratioY = position.getY() / oldRoomHeight;
            newY = ratioY * newRoomHeight;
        }
        else if (anchoredRight) {
            newX = newRoomWidth - dimension.getWidth();
            float ratioY = position.getY() / oldRoomHeight;
            newY = ratioY * newRoomHeight;
        }
        else if (anchoredTop) {
            newY = 0;
            float ratioX = position.getX() / oldRoomWidth;
            newX = ratioX * newRoomWidth;
        }
        else if (anchoredBottom) {
            newY = newRoomHeight - dimension.getLenght();
            float ratioX = position.getX() / oldRoomWidth;
            newX = ratioX * newRoomWidth;
        }
        
        position.setX(newX);
        position.setY(newY);
        dimension.setWidth(newWidth);
        dimension.setLength(newHeight);
    }
}