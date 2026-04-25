package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Furniture;
import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour modifier un meuble (position et/ou dimensions)
 */
public class UpdateFurnitureCommand implements Command {
    private final Room room;
    private final int furnitureId;
    private final float newWidth;
    private final float newDepth;
    private final float newX;
    private final float newY;
    
    private float oldWidth;
    private float oldDepth;
    private float oldX;
    private float oldY;
    private Float oldDrainLocalX;
    private Float oldDrainLocalY;

    public UpdateFurnitureCommand(Room room, int furnitureId, float newWidth, float newDepth, float newX, float newY) {
        this.room = room;
        this.furnitureId = furnitureId;
        this.newWidth = newWidth;
        this.newDepth = newDepth;
        this.newX = newX;
        this.newY = newY;
    }

    /**
     * Constructeur avec anciennes valeurs explicites (pour le drag)
     */
    public UpdateFurnitureCommand(Room room, int furnitureId, float oldWidth, float oldDepth, float oldX, float oldY, float newWidth, float newDepth, float newX, float newY) {
        this.room = room;
        this.furnitureId = furnitureId;
        this.oldWidth = oldWidth;
        this.oldDepth = oldDepth;
        this.oldX = oldX;
        this.oldY = oldY;
        this.newWidth = newWidth;
        this.newDepth = newDepth;
        this.newX = newX;
        this.newY = newY;
    }

    @Override
    public void execute() {
        for (Furniture f : room.getFurnitureList()) {
            if (f.getId() == furnitureId) {
                if (oldWidth == 0 && oldDepth == 0) {
                    oldWidth = f.getDimension().getWidth();
                    oldDepth = f.getDimension().getLenght();
                    oldX = f.getPosition().getX();
                    oldY = f.getPosition().getY();
                    oldDrainLocalX = f.getDrainLocalX();
                    oldDrainLocalY = f.getDrainLocalY();
                }
                
                if (f.hasDrain() && oldWidth > 0 && oldDepth > 0) {
                    float ratioX = newWidth / oldWidth;
                    float ratioY = newDepth / oldDepth;
                    
                    float newDrainLocalX = f.getDrainLocalX() * ratioX;
                    float newDrainLocalY = f.getDrainLocalY() * ratioY;
                    
                    newDrainLocalX = Math.max(0, Math.min(newDrainLocalX, newWidth));
                    newDrainLocalY = Math.max(0, Math.min(newDrainLocalY, newDepth));
                    
                    f.setDrainLocalPosition(newDrainLocalX, newDrainLocalY);
                }
                
                f.setDimension(new Dimension(newDepth, newWidth));
                f.setPosition(new Position(newX, newY));
                break;
            }
        }
    }

    @Override
    public void undo() {
        for (Furniture f : room.getFurnitureList()) {
            if (f.getId() == furnitureId) {
                f.setDimension(new Dimension(oldDepth, oldWidth));
                f.setPosition(new Position(oldX, oldY));
                
                if (oldDrainLocalX != null && oldDrainLocalY != null) {
                    f.setDrainLocalPosition(oldDrainLocalX, oldDrainLocalY);
                }
                break;
            }
        }
    }
}
