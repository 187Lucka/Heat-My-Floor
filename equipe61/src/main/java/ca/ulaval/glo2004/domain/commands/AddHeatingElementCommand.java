package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.HeatingElement;
import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour ajouter un élément chauffant
 * Peut être placé sur un mur spécifique avec une distance le long du mur
 */
public class AddHeatingElementCommand implements Command {
    private final Room room;
    private final int heatingElementId;
    private final float width;
    private final float depth;
    private final int wallId; // -1 pour placement libre, >= 0 pour placement sur un mur spécifique
    private final float distanceOnWall; // Distance depuis le début du mur (ignoré si wallId == -1)
    private final float clickX; // Position de clic (utilisée si wallId == -1)
    private final float clickY;
    
    // Position finale calculée
    private float finalX;
    private float finalY;
    private float finalRotation;

    /**
     * Constructeur pour placement libre (sans mur spécifique)
     */
    public AddHeatingElementCommand(Room room, int heatingElementId, float width, float depth, float clickX, float clickY) {
        this(room, heatingElementId, width, depth, -1, 0, clickX, clickY);
    }
    
    /**
     * Constructeur pour placement sur un mur spécifique
     */
    public AddHeatingElementCommand(Room room, int heatingElementId, float width, float depth, int wallId, float distanceOnWall, float clickX, float clickY) {
        this.room = room;
        this.heatingElementId = heatingElementId;
        this.width = width;
        this.depth = depth;
        this.wallId = wallId;
        this.distanceOnWall = distanceOnWall;
        this.clickX = clickX;
        this.clickY = clickY;
    }

    @Override
    public void execute() {
        HeatingElement newElement = new HeatingElement();
        newElement.setId(heatingElementId);
        newElement.setDimension(new Dimension(depth, width));
        
        // Si un mur spécifique est sélectionné
        if (wallId >= 0 && wallId < room.getWallCount()) {
            // Calculer la position sur le mur
            float[] positionData = room.calculatePositionOnWall(wallId, distanceOnWall, width, depth);
            finalX = positionData[0];
            finalY = positionData[1];
            finalRotation = positionData[2];
            
            newElement.setWallId(wallId);
            newElement.setDistanceOnWall(distanceOnWall);
            
            System.out.println("Élément chauffant placé sur le mur " + wallId);
            System.out.println("Distance sur le mur: " + distanceOnWall + " pouces");
            System.out.println("Position: (" + finalX + ", " + finalY + ")");
            System.out.println("Rotation: " + finalRotation + "°");
        } else {
            // Placement libre
            if (room.isIrregular()) {
                // Si position 0,0, placer sur le mur 1 par défaut (entre point 1 et point 2)
                if (clickX == 0 && clickY == 0) {
                    // Mur 1 (point 1 → 2) dans l'interface = wallId 0 dans le code
                    int targetWallId = 0;
                    
                    // Calculer la longueur du mur pour placer au milieu
                    float wallLength = room.getWallLength(targetWallId);
                    float centerDistance = (wallLength - width) / 2;  // Centrer l'élément
                    if (centerDistance < 0) centerDistance = 0;  // Si élément trop large
                    
                    float[] positionData = room.calculatePositionOnWall(targetWallId, centerDistance, width, depth);
                    finalX = positionData[0];
                    finalY = positionData[1];
                    finalRotation = positionData[2];
                    newElement.setWallId(targetWallId);
                    newElement.setDistanceOnWall(centerDistance);
                    
                    System.out.println("=== PLACEMENT PAR DÉFAUT (0,0) ===");
                    System.out.println("Mur ciblé: " + room.getWallName(targetWallId));
                    System.out.println("WallId: " + targetWallId);
                    System.out.println("Longueur mur: " + wallLength + " pouces");
                    System.out.println("Distance (centré): " + centerDistance + " pouces");
                    System.out.println("Position: (" + finalX + ", " + finalY + ")");
                    System.out.println("Rotation: " + finalRotation + "°");
                    System.out.println("===================================");
                } else {
                    // Pour pièces irrégulières: coller automatiquement au mur le plus proche
                    float[] snappedPosition = room.snapToNearestWall(clickX, clickY, width, depth);
                    finalX = snappedPosition[0];
                    finalY = snappedPosition[1];
                    finalRotation = snappedPosition[2];
                    int snappedWallId = (int) snappedPosition[3];
                    float distanceAlongWall = snappedPosition[4];
                    
                    newElement.setWallId(snappedWallId);
                    newElement.setDistanceOnWall(distanceAlongWall);
                    
                    System.out.println("Élément chauffant collé au mur le plus proche (mur " + snappedWallId + ")");
                    System.out.println("Distance sur le mur: " + distanceAlongWall + " pouces");
                    System.out.println("Position ajustée: (" + finalX + ", " + finalY + ")");
                    System.out.println("Rotation: " + finalRotation + "°");
                }
            } else {
                // Pièce régulière: utiliser directement les coordonnées
                finalX = clickX;
                finalY = clickY;
                finalRotation = 0;
                newElement.setWallId(-1);
                
                System.out.println("Élément chauffant placé aux coordonnées: (" + finalX + ", " + finalY + ")");
            }
        }
        
        newElement.setPosition(new Position(finalX, finalY));
        newElement.setRotation(finalRotation);
        room.getHeatingElementsList().add(newElement);
    }
    
    /**
     * Calcule la position optimale sur un mur
     */
    private Position calculateOptimalPosition(Position p1, Position p2, 
                                             float elementWidth, float elementDepth, 
                                             float wallLength) {
        float x1 = p1.getX();
        float y1 = p1.getY();
        float x2 = p2.getX();
        float y2 = p2.getY();
        
        // Vecteur du mur
        float wallDx = x2 - x1;
        float wallDy = y2 - y1;
        float wallLen = (float) Math.sqrt(wallDx * wallDx + wallDy * wallDy);
        float wallDirX = wallDx / wallLen;
        float wallDirY = wallDy / wallLen;
        
        // Normale vers l'intérieur
        float normalX = -wallDirY;
        float normalY = wallDirX;
        
        float midX = (x1 + x2) / 2;
        float midY = (y1 + y2) / 2;
        float testX = midX + normalX * 5;
        float testY = midY + normalY * 5;
        
        if (!room.isPointInsidePolygon(testX, testY)) {
            normalX = -normalX;
            normalY = -normalY;
        }
        
        // Centrer l'élément
        float offset = Math.max(0, (wallLength - elementWidth) / 2);
        
        float wallPointX = x1 + wallDirX * offset;
        float wallPointY = y1 + wallDirY * offset;
        
        // Décaler vers l'intérieur
        float posX = wallPointX + normalX * elementDepth;
        float posY = wallPointY + normalY * elementDepth;
        
        return new Position(posX, posY);
    }

    @Override
    public void undo() {
        room.getHeatingElementsList().removeIf(h -> h.getId() == heatingElementId);
    }
}