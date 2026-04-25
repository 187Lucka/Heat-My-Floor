package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.utils.Position;
import java.util.ArrayList;
import java.util.List;

/**
 * Commande pour basculer entre mode rectangulaire et mode irrégulier
 */
public class ToggleRoomModeCommand implements Command {
    private Room room;
    private boolean wasIrregular;
    private List<Position> savedPolygonPoints;

    public ToggleRoomModeCommand(Room room) {
        this.room = room;
        this.wasIrregular = room.isIrregular();
        this.savedPolygonPoints = new ArrayList<>(room.getPolygonPoints());
    }

    @Override
    public void execute() {
        room.setIrregular(!wasIrregular);
    }

    @Override
    public void undo() {
        room.setIrregular(wasIrregular);
        room.setPolygonPoints(savedPolygonPoints);
    }
}
