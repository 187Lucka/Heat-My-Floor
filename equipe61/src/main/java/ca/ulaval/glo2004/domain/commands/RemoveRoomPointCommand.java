package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour supprimer un point du polygone d'une pièce irrégulière
 */
public class RemoveRoomPointCommand implements Command {
    private Room room;
    private int index;
    private Position removedPoint;

    public RemoveRoomPointCommand(Room room, int index) {
        this.room = room;
        this.index = index;
    }

    @Override
    public void execute() {
        if (index >= 0 && index < room.getPolygonPoints().size()) {
            removedPoint = room.getPolygonPoints().get(index);
            room.removePolygonPoint(index);
        }
    }

    @Override
    public void undo() {
        if (removedPoint != null) {
            room.getPolygonPoints().add(index, removedPoint);
        }
    }
}
