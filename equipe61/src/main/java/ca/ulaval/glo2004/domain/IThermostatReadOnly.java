    package ca.ulaval.glo2004.domain;

import ca.ulaval.glo2004.utils.Position;

/**
 * Interface en lecture seule pour un thermostat
 */
public interface IThermostatReadOnly {
    int getId();
    Position getPosition();
    int getWallId(); // ID du mur (0-3 pour rectangulaire, 0-N pour irrégulière)
    float getDistanceOnWall(); // Distance depuis le début du mur (en pouces)
}
