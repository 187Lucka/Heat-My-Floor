package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.domain.Thermostat;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour ajouter un thermostat
 */
public class AddThermostatCommand implements Command {
    private final Room room;
    private final int thermostatId;
    private final int wallId;
    private final float distanceOnWall;

    public AddThermostatCommand(Room room, int thermostatId, int wallId, float distanceOnWall) {
        this.room = room;
        this.thermostatId = thermostatId;
        this.wallId = wallId;
        this.distanceOnWall = distanceOnWall;
    }

    @Override
    public void execute() {
        Thermostat thermostat = new Thermostat();
        thermostat.setId(thermostatId);
        thermostat.setWallId(wallId);
        thermostat.setDistanceOnWall(distanceOnWall);
        
        // Calculer la position en fonction du mur
        float[] posData = room.calculateThermostatPositionOnWall(wallId, distanceOnWall);
        thermostat.setPosition(new Position(posData[0], posData[1]));
        
        room.getThermostatsList().add(thermostat);
    }

    @Override
    public void undo() {
        room.getThermostatsList().removeIf(t -> t.getId() == thermostatId);
    }
}
