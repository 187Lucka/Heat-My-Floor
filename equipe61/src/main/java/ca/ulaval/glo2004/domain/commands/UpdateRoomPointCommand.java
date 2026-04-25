package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour modifier la position d'un point du polygone
 */
public class UpdateRoomPointCommand implements Command {
    private Room room;
    private int index;
    private Position oldPosition;
    private Position newPosition;

    public UpdateRoomPointCommand(Room room, int index, Position newPosition) {
        this.room = room;
        this.index = index;
        this.newPosition = newPosition;
    }

    @Override
    public void execute() {
        if (index >= 0 && index < room.getPolygonPoints().size()) {
            oldPosition = room.getPolygonPoints().get(index);
            room.updatePolygonPoint(index, newPosition);
        }
    }

    @Override
    public void undo() {
        if (oldPosition != null) {
            room.updatePolygonPoint(index, oldPosition);
        }
    }
}
