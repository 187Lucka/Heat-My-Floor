package ca.ulaval.glo2004.domain;

import ca.ulaval.glo2004.utils.Position;

/**
 * Représente un thermostat positionné sur un des murs de la pièce
 */
public class Thermostat implements IThermostatReadOnly {
    private int id;
    private Position position;
    private int wallId = -1; // ID du mur sur lequel le thermostat est placé (-1 = non ancré)
    private float distanceOnWall = 0; // Distance depuis le début du mur (en pouces)
    
    public int getId() { return id; }
    public Position getPosition() { return position; }
    public int getWallId() { return wallId; }
    public float getDistanceOnWall() { return distanceOnWall; }
    
    public void setId(int id) { this.id = id; }
    public void setPosition(Position position) { this.position = position; }
    public void setWallId(int wallId) { this.wallId = wallId; }
    public void setDistanceOnWall(float distance) { this.distanceOnWall = distance; }
}
