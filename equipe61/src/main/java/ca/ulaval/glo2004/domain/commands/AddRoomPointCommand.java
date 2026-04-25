package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour ajouter un point au polygone d'une pièce irrégulière
 */
public class AddRoomPointCommand implements Command {
    private Room room;
    private Position point;
    private int addedIndex;

    public AddRoomPointCommand(Room room, Position point) {
        this.room = room;
        this.point = point;
        this.addedIndex = -1;
    }

    @Override
    public void execute() {
        room.addPolygonPoint(point);
        addedIndex = room.getPolygonPoints().size() - 1;
    }

    @Override
    public void undo() {
        if (addedIndex >= 0) {
            room.removePolygonPoint(addedIndex);
        }
    }
}
