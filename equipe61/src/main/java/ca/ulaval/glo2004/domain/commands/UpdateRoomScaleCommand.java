package ca.ulaval.glo2004.domain.commands;

import java.util.ArrayList;
import java.util.List;

import ca.ulaval.glo2004.domain.Furniture;
import ca.ulaval.glo2004.domain.HeatingElement;
import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.domain.Thermostat;
import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour gérer le redimensionnement proportionnel des pièces irrégulières
 */
public class UpdateRoomScaleCommand implements Command {
    private final Room room;
    private final float scaleX;
    private final float scaleY;
    private final Position pivotPoint; // Point fixe autour duquel on redimensionne
    
    // États pour undo
    private final List<PolygonPointState> polygonPointStates = new ArrayList<>();
    private final List<FurnitureState> furnitureStates = new ArrayList<>();
    private final List<HeatingElementState> heatingElementStates = new ArrayList<>();
    private final List<ThermostatState> thermostatStates = new ArrayList<>();
    
    private static class PolygonPointState {
        Position oldPosition;
        Position newPosition;
    }
    
    private static class FurnitureState {
        int id;
        Position oldPosition;
        Dimension oldDimension;
        Position newPosition;
        Dimension newDimension;
    }
    
    private static class HeatingElementState {
        int id;
        Position oldPosition;
        Dimension oldDimension;
        Position newPosition;
        Dimension newDimension;
    }
    
    private static class ThermostatState {
        int id;
        Position oldPosition;
        Position newPosition;
        int wallId;
        float oldDistanceOnWall;
        float newDistanceOnWall;
    }

    /**
     * Constructeur pour le redimensionnement proportionnel
     * 
     * @param room La pièce à redimensionner
     * @param scaleX Facteur d'échelle en X (1.0 = pas de changement, 2.0 = double, 0.5 = moitié)
     * @param scaleY Facteur d'échelle en Y
     * @param pivotPoint Point fixe autour duquel s'effectue le redimensionnement (généralement le centre)
     */
    public UpdateRoomScaleCommand(Room room, float scaleX, float scaleY, Position pivotPoint) {
        this.room = room;
        this.scaleX = scaleX;
        this.scaleY = scaleY;
        this.pivotPoint = pivotPoint;
    }

    @Override
    public void execute() {
        // Sauvegarder l'état actuel des points du polygone
        polygonPointStates.clear();
        for (Position point : room.getPolygonPoints()) {
            PolygonPointState state = new PolygonPointState();
            state.oldPosition = new Position(point.getX(), point.getY());
            polygonPointStates.add(state);
        }

        // Sauvegarder l'état actuel des meubles
        furnitureStates.clear();
        for (Furniture furniture : room.getFurnitureList()) {
            FurnitureState state = new FurnitureState();
            state.id = furniture.getId();
            state.oldPosition = new Position(furniture.getPosition().getX(), furniture.getPosition().getY());
            state.oldDimension = new Dimension(furniture.getDimension().getLenght(), furniture.getDimension().getWidth());
            furnitureStates.add(state);
        }

        // Sauvegarder l'état actuel des éléments chauffants
        heatingElementStates.clear();
        for (HeatingElement element : room.getHeatingElementsList()) {
            HeatingElementState state = new HeatingElementState();
            state.id = element.getId();
            state.oldPosition = new Position(element.getPosition().getX(), element.getPosition().getY());
            state.oldDimension = new Dimension(element.getDimension().getLenght(), element.getDimension().getWidth());
            heatingElementStates.add(state);
        }

        // Sauvegarder l'état actuel des thermostats
        thermostatStates.clear();
        for (Thermostat thermostat : room.getThermostatsList()) {
            ThermostatState state = new ThermostatState();
            state.id = thermostat.getId();
            state.oldPosition = new Position(thermostat.getPosition().getX(), thermostat.getPosition().getY());
            state.wallId = thermostat.getWallId();
            state.oldDistanceOnWall = thermostat.getDistanceOnWall();
            thermostatStates.add(state);
        }

        // Appliquer le redimensionnement proportionnel aux points du polygone
        for (int i = 0; i < room.getPolygonPoints().size(); i++) {
            Position point = room.getPolygonPoints().get(i);
            PolygonPointState state = polygonPointStates.get(i);
            
            // Calculer la nouvelle position relative au point pivot
            float relX = point.getX() - pivotPoint.getX();
            float relY = point.getY() - pivotPoint.getY();
            
            float newX = pivotPoint.getX() + relX * scaleX;
            float newY = pivotPoint.getY() + relY * scaleY;
            
            state.newPosition = new Position(newX, newY);
            point.setX(newX);
            point.setY(newY);
        }

        // Redimensionner proportionnellement les meubles
        for (int i = 0; i < room.getFurnitureList().size(); i++) {
            Furniture furniture = room.getFurnitureList().get(i);
            FurnitureState state = furnitureStates.get(i);
            
            // Calculer la nouvelle position relative au point pivot
            float relX = furniture.getPosition().getX() - pivotPoint.getX();
            float relY = furniture.getPosition().getY() - pivotPoint.getY();
            
            float newX = pivotPoint.getX() + relX * scaleX;
            float newY = pivotPoint.getY() + relY * scaleY;
            
            // Redimensionner le meuble proportionnellement
            float newWidth = furniture.getDimension().getWidth() * scaleX;
            float newDepth = furniture.getDimension().getLenght() * scaleY;
            
            state.newPosition = new Position(newX, newY);
            state.newDimension = new Dimension(newDepth, newWidth);
            
            furniture.setPosition(state.newPosition);
            furniture.setDimension(state.newDimension);
        }

        // Redimensionner proportionnellement les éléments chauffants
        for (int i = 0; i < room.getHeatingElementsList().size(); i++) {
            HeatingElement element = room.getHeatingElementsList().get(i);
            HeatingElementState state = heatingElementStates.get(i);
            
            // Calculer la nouvelle position relative au point pivot
            float relX = element.getPosition().getX() - pivotPoint.getX();
            float relY = element.getPosition().getY() - pivotPoint.getY();
            
            float newX = pivotPoint.getX() + relX * scaleX;
            float newY = pivotPoint.getY() + relY * scaleY;
            
            // Redimensionner l'élément proportionnellement
            float newWidth = element.getDimension().getWidth() * scaleX;
            float newDepth = element.getDimension().getLenght() * scaleY;
            
            state.newPosition = new Position(newX, newY);
            state.newDimension = new Dimension(newDepth, newWidth);
            
            element.setPosition(state.newPosition);
            element.setDimension(state.newDimension);
        }

        // Redimensionner proportionnellement les thermostats
        for (int i = 0; i < room.getThermostatsList().size(); i++) {
            Thermostat thermostat = room.getThermostatsList().get(i);
            ThermostatState state = thermostatStates.get(i);
            
            // Calculer la nouvelle position relative au point pivot
            float relX = thermostat.getPosition().getX() - pivotPoint.getX();
            float relY = thermostat.getPosition().getY() - pivotPoint.getY();
            
            float newX = pivotPoint.getX() + relX * scaleX;
            float newY = pivotPoint.getY() + relY * scaleY;
            
            state.newPosition = new Position(newX, newY);
            
            thermostat.setPosition(state.newPosition);
            
            // Si le thermostat est ancré à un mur, recalculer la distance sur le mur
            if (thermostat.getWallId() != -1) {
                // La distance sur le mur doit aussi être mise à l'échelle
                float avgScale = (scaleX + scaleY) / 2.0f; // Utiliser la moyenne des échelles
                state.newDistanceOnWall = thermostat.getDistanceOnWall() * avgScale;
                thermostat.setDistanceOnWall(state.newDistanceOnWall);
            }
        }

        // Normaliser le polygone pour qu'il reste avec (0,0) en bas à gauche
        room.normalizePolygonToOrigin();
        
        // Régénérer le fil chauffant si nécessaire
        room.autoRegenerateHeatingWireIfPossible();
    }

    @Override
    public void undo() {
        // Restaurer les points du polygone
        for (int i = 0; i < polygonPointStates.size(); i++) {
            PolygonPointState state = polygonPointStates.get(i);
            Position point = room.getPolygonPoints().get(i);
            point.setX(state.oldPosition.getX());
            point.setY(state.oldPosition.getY());
        }

        // Restaurer les meubles
        for (FurnitureState state : furnitureStates) {
            for (Furniture furniture : room.getFurnitureList()) {
                if (furniture.getId() == state.id) {
                    furniture.setPosition(state.oldPosition);
                    furniture.setDimension(state.oldDimension);
                    break;
                }
            }
        }

        // Restaurer les éléments chauffants
        for (HeatingElementState state : heatingElementStates) {
            for (HeatingElement element : room.getHeatingElementsList()) {
                if (element.getId() == state.id) {
                    element.setPosition(state.oldPosition);
                    element.setDimension(state.oldDimension);
                    break;
                }
            }
        }

        // Restaurer les thermostats
        for (ThermostatState state : thermostatStates) {
            for (Thermostat thermostat : room.getThermostatsList()) {
                if (thermostat.getId() == state.id) {
                    thermostat.setPosition(state.oldPosition);
                    thermostat.setDistanceOnWall(state.oldDistanceOnWall);
                    break;
                }
            }
        }

        // Normaliser le polygone
        room.normalizePolygonToOrigin();
        
        // Régénérer le fil chauffant
        room.autoRegenerateHeatingWireIfPossible();
    }
}