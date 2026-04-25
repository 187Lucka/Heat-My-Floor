package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.HeatingElement;
import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour modifier un élément chauffant (position, dimensions, mur)
 */
public class UpdateHeatingElementCommand implements Command {
    private final Room room;
    private final int heatingElementId;
    private final float newWidth;
    private final float newDepth;
    private final float newX;
    private final float newY;
    private final float newRotation;
    private final int newWallId;
    private final float newDistanceOnWall;
    
    private float oldWidth;
    private float oldDepth;
    private float oldX;
    private float oldY;
    private float oldRotation;
    private int oldWallId;
    private float oldDistanceOnWall;

    /**
     * Constructeur simple (sans wallId - pour compatibilité)
     */
    public UpdateHeatingElementCommand(Room room, int heatingElementId, float newWidth, float newDepth, float newX, float newY) {
        this(room, heatingElementId, newWidth, newDepth, newX, newY, 0, -1, 0);
    }

    /**
     * Constructeur avec anciennes valeurs explicites (pour le drag)
     */
    public UpdateHeatingElementCommand(Room room, int heatingElementId, float oldWidth, float oldDepth, float oldX, float oldY, float newWidth, float newDepth, float newX, float newY) {
        this.room = room;
        this.heatingElementId = heatingElementId;
        this.oldWidth = oldWidth;
        this.oldDepth = oldDepth;
        this.oldX = oldX;
        this.oldY = oldY;
        this.newWidth = newWidth;
        this.newDepth = newDepth;
        this.newX = newX;
        this.newY = newY;
        this.newRotation = 0;
        this.newWallId = -1;
        this.newDistanceOnWall = 0;
    }
    
    /**
     * Constructeur complet avec support du mur
     */
    public UpdateHeatingElementCommand(Room room, int heatingElementId, 
                                      float newWidth, float newDepth, 
                                      float newX, float newY, float newRotation,
                                      int newWallId, float newDistanceOnWall) {
        this.room = room;
        this.heatingElementId = heatingElementId;
        this.newWidth = newWidth;
        this.newDepth = newDepth;
        this.newX = newX;
        this.newY = newY;
        this.newRotation = newRotation;
        this.newWallId = newWallId;
        this.newDistanceOnWall = newDistanceOnWall;
    }

    @Override
    public void execute() {
        for (HeatingElement h : room.getHeatingElementsList()) {
            if (h.getId() == heatingElementId) {
                // Sauvegarder les anciennes valeurs si pas déjà fait
                if (oldWidth == 0 && oldDepth == 0) {
                    oldWidth = h.getDimension().getWidth();
                    oldDepth = h.getDimension().getLenght();
                    oldX = h.getPosition().getX();
                    oldY = h.getPosition().getY();
                    oldRotation = h.getRotation();
                    oldWallId = h.getWallId();
                    oldDistanceOnWall = h.getDistanceOnWall();
                }
                
                // Appliquer les nouvelles valeurs
                h.setDimension(new Dimension(newDepth, newWidth));
                h.setPosition(new Position(newX, newY));
                
                if (newRotation != 0) {
                    h.setRotation(newRotation);
                }
                
                if (newWallId >= 0) {
                    h.setWallId(newWallId);
                    h.setDistanceOnWall(newDistanceOnWall);
                }
                
                break;
            }
        }
    }

    @Override
    public void undo() {
        for (HeatingElement h : room.getHeatingElementsList()) {
            if (h.getId() == heatingElementId) {
                h.setDimension(new Dimension(oldDepth, oldWidth));
                h.setPosition(new Position(oldX, oldY));
                h.setRotation(oldRotation);
                h.setWallId(oldWallId);
                h.setDistanceOnWall(oldDistanceOnWall);
                break;
            }
        }
    }
}