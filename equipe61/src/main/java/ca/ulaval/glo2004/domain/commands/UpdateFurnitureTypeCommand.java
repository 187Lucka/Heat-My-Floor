package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Furniture;
import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.utils.FurnitureType;

/**
 * Commande pour modifier le type d'un meuble
 */
public class UpdateFurnitureTypeCommand implements Command {
    private final Room room;
    private final int furnitureId;
    private final String newType;
    private String oldType;

    public UpdateFurnitureTypeCommand(Room room, int furnitureId, String newType) {
        this.room = room;
        this.furnitureId = furnitureId;
        this.newType = newType;
    }

    @Override
    public void execute() {
        for (Furniture f : room.getFurnitureList()) {
            if (f.getId() == furnitureId && !f.getIsDrain()) {
                oldType = f.getType().name();
                
                f.setType(FurnitureType.valueOf(newType));
                break;
            }
        }
    }

    @Override
    public void undo() {
        if (oldType != null) {
            for (Furniture f : room.getFurnitureList()) {
                if (f.getId() == furnitureId && !f.getIsDrain()) {
                    f.setType(FurnitureType.valueOf(oldType));
                    break;
                }
            }
        }
    }
}
