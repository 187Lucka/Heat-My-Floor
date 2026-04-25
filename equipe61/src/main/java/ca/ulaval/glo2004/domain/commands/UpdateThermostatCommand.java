package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.domain.Thermostat;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour déplacer un thermostat le long d'un mur
 */
public class UpdateThermostatCommand implements Command {
    private final Room room;
    private final int thermostatId;
    private final int newWallId;
    private final float newDistanceOnWall;
    
    private int oldWallId;
    private float oldDistanceOnWall;

    public UpdateThermostatCommand(Room room, int thermostatId, int newWallId, float newDistanceOnWall) {
        this.room = room;
        this.thermostatId = thermostatId;
        this.newWallId = newWallId;
        this.newDistanceOnWall = newDistanceOnWall;
    }

    @Override
    public void execute() {
        for (Thermostat t : room.getThermostatsList()) {
            if (t.getId() == thermostatId) {
                oldWallId = t.getWallId();
                oldDistanceOnWall = t.getDistanceOnWall();
                
                t.setWallId(newWallId);
                t.setDistanceOnWall(newDistanceOnWall);
                
                // Calculer la nouvelle position
                float[] posData = room.calculateThermostatPositionOnWall(newWallId, newDistanceOnWall);
                t.setPosition(new Position(posData[0], posData[1]));
                break;
            }
        }
    }

    @Override
    public void undo() {
        for (Thermostat t : room.getThermostatsList()) {
            if (t.getId() == thermostatId) {
                t.setWallId(oldWallId);
                t.setDistanceOnWall(oldDistanceOnWall);
                
                // Recalculer l'ancienne position
                float[] posData = room.calculateThermostatPositionOnWall(oldWallId, oldDistanceOnWall);
                t.setPosition(new Position(posData[0], posData[1]));
                break;
            }
        }
    }
}
