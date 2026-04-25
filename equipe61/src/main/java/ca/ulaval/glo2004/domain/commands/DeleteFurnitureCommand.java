package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Furniture;
import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour supprimer un meuble
 */
public class DeleteFurnitureCommand implements Command {
    private final Room room;
    private final int furnitureId;
    private Furniture deletedFurniture;

    public DeleteFurnitureCommand(Room room, int furnitureId) {
        this.room = room;
        this.furnitureId = furnitureId;
    }

    @Override
    public void execute() {
        for (Furniture f : room.getFurnitureList()) {
            if (f.getId() == furnitureId) {
                deletedFurniture = new Furniture();
                deletedFurniture.setId(f.getId());
                deletedFurniture.setType(f.getType());
                deletedFurniture.setDimension(new Dimension(f.getDimension().getLenght(), f.getDimension().getWidth()));
                deletedFurniture.setPosition(new Position(f.getPosition().getX(), f.getPosition().getY()));
                
                if (f.getIsDrain()) {
                    deletedFurniture.setDrainLocalPosition(f.getDrainLocalX(), f.getDrainLocalY());
                } else {
                    deletedFurniture.setDrainLocalPosition(null, null);
                }
                break;
            }
        }
        room.getFurnitureList().removeIf(f -> f.getId() == furnitureId);
    }

    @Override
    public void undo() {
        if (deletedFurniture != null) {
            room.getFurnitureList().add(deletedFurniture);
        }
    }
}
