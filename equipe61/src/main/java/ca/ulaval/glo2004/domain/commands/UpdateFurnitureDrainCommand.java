package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.Furniture;
import ca.ulaval.glo2004.domain.Room;

/**
 * Commande pour modifier la position et la taille du drain d'un meuble
 */
public class UpdateFurnitureDrainCommand implements Command {
    private final Room room;
    private final int furnitureId;
    private final float newDrainLocalX;
    private final float newDrainLocalY;
    private final float newDrainDiameter;
    
    private float oldDrainLocalX;
    private float oldDrainLocalY;
    private Float oldDrainDiameter;

    public UpdateFurnitureDrainCommand(Room room, int furnitureId, float newDrainLocalX, float newDrainLocalY, float newDrainDiameter) {
        this.room = room;
        this.furnitureId = furnitureId;
        this.newDrainLocalX = newDrainLocalX;
        this.newDrainLocalY = newDrainLocalY;
        this.newDrainDiameter = newDrainDiameter;
    }

    @Override
    public void execute() {
        for (Furniture f : room.getFurnitureList()) {
            if (f.getId() == furnitureId) {
                // Sauvegarder les anciennes valeurs
                if (f.getDrainLocalX() != null && f.getDrainLocalY() != null) {
                    oldDrainLocalX = f.getDrainLocalX();
                    oldDrainLocalY = f.getDrainLocalY();
                } else {
                    // Si le drain n'existait pas, utiliser le centre comme valeur par défaut
                    oldDrainLocalX = f.getDimension().getWidth() / 2f;
                    oldDrainLocalY = f.getDimension().getLenght() / 2f;
                }
                oldDrainDiameter = f.getDrainDiameter();
                
                // Appliquer les nouvelles valeurs
                f.setDrainLocalPosition(newDrainLocalX, newDrainLocalY);
                f.setDrainDiameter(newDrainDiameter);
                break;
            }
        }
    }

    @Override
    public void undo() {
        for (Furniture f : room.getFurnitureList()) {
            if (f.getId() == furnitureId) {
                f.setDrainLocalPosition(oldDrainLocalX, oldDrainLocalY);
                f.setDrainDiameter(oldDrainDiameter);
                break;
            }
        }
    }
}
