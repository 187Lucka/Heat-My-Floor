package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Furniture;
import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.FurnitureType;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour ajouter un meuble
 */
public class AddFurnitureCommand implements Command {
    private final Room room;
    private final int furnitureId;
    private final String type;
    private final float width;
    private final float depth;
    private final float x;
    private final float y;
    private final Float drainLocalX;
    private final Float drainLocalY;

    public AddFurnitureCommand(Room room, int furnitureId, String type, float width, float depth, float x, float y, Float drainLocalX, Float drainLocalY) {
        this.room = room;
        this.furnitureId = furnitureId;
        this.type = type;
        this.width = width;
        this.depth = depth;
        this.x = x;
        this.y = y;
        this.drainLocalX = drainLocalX;
        this.drainLocalY = drainLocalY;
    }

    @Override
    public void execute() {
        Furniture newFurniture = new Furniture();
        newFurniture.setId(furnitureId);
        newFurniture.setType(FurnitureType.valueOf(type));
        newFurniture.setDimension(new Dimension(depth, width));
        newFurniture.setPosition(new Position(x, y));
        
        if (drainLocalX != null && drainLocalY != null) {
            newFurniture.setDrainLocalPosition(drainLocalX, drainLocalY);
        } else {
            newFurniture.setDrainLocalPosition(null, null);
        }
        
        room.getFurnitureList().add(newFurniture);
    }

    @Override
    public void undo() {
        room.getFurnitureList().removeIf(f -> f.getId() == furnitureId);
    }
}
