package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.domain.Thermostat;

/**
 * Commande pour supprimer un thermostat
 */
public class DeleteThermostatCommand implements Command {
    private final Room room;
    private final int thermostatId;
    private Thermostat savedThermostat;

    public DeleteThermostatCommand(Room room, int thermostatId) {
        this.room = room;
        this.thermostatId = thermostatId;
    }

    @Override
    public void execute() {
        for (Thermostat t : room.getThermostatsList()) {
            if (t.getId() == thermostatId) {
                savedThermostat = t;
                room.getThermostatsList().remove(t);
                break;
            }
        }
    }

    @Override
    public void undo() {
        if (savedThermostat != null) {
            room.getThermostatsList().add(savedThermostat);
        }
    }
}
