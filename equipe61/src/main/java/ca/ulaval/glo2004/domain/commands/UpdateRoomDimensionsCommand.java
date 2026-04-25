package ca.ulaval.glo2004.domain.commands;

import java.util.ArrayList;
import java.util.List;

import ca.ulaval.glo2004.domain.Furniture;
import ca.ulaval.glo2004.domain.HeatingElement;
import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.domain.Thermostat;
import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.Position;
import ca.ulaval.glo2004.utils.RoomDimensions;

public class UpdateRoomDimensionsCommand implements Command {
    private final Room room;
    private final RoomDimensions roomDimensions;
    private final float newWidth;
    private final float newHeight;
    private final float oldWidth;
    private final float oldHeight;
    
    private final List<FurnitureState> furnitureStates = new ArrayList<>();
    private final List<HeatingElementState> heatingElementStates = new ArrayList<>();
    private final List<ThermostatState> thermostatStates = new ArrayList<>();
    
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
        int wallId;
        float oldDistanceOnWall;
        Position oldPosition;
    }

    public UpdateRoomDimensionsCommand(Room room, RoomDimensions roomDimensions, 
                                        float newWidth, float newHeight, 
                                        float oldWidth, float oldHeight) {
        this.room = room;
        this.roomDimensions = roomDimensions;
        this.newWidth = newWidth;
        this.newHeight = newHeight;
        this.oldWidth = oldWidth;
        this.oldHeight = oldHeight;
    }

    @Override
    public void execute() {
        furnitureStates.clear();
        for (Furniture furniture : room.getFurnitureList()) {
            FurnitureState state = new FurnitureState();
            state.id = furniture.getId();
            state.oldPosition = new Position(furniture.getPosition().getX(), furniture.getPosition().getY());
            state.oldDimension = new Dimension(furniture.getDimension().getLenght(), furniture.getDimension().getWidth());
            furnitureStates.add(state);
        }

        heatingElementStates.clear();
        for (HeatingElement element : room.getHeatingElementsList()) {
            HeatingElementState state = new HeatingElementState();
            state.id = element.getId();
            state.oldPosition = new Position(element.getPosition().getX(), element.getPosition().getY());
            state.oldDimension = new Dimension(element.getDimension().getLenght(), element.getDimension().getWidth());
            heatingElementStates.add(state);
        }

        thermostatStates.clear();
        for (Thermostat thermostat : room.getThermostatsList()) {
            ThermostatState state = new ThermostatState();
            state.id = thermostat.getId();
            state.wallId = thermostat.getWallId();
            state.oldDistanceOnWall = thermostat.getDistanceOnWall();
            state.oldPosition = new Position(thermostat.getPosition().getX(), thermostat.getPosition().getY());
            thermostatStates.add(state);
        }

        float ratioX = newWidth / oldWidth;
        float ratioY = newHeight / oldHeight;

        for (int i = 0; i < room.getFurnitureList().size(); i++) {
            Furniture furniture = room.getFurnitureList().get(i);
            FurnitureState state = furnitureStates.get(i);
            
            float newX = furniture.getPosition().getX() * ratioX;
            float newY = furniture.getPosition().getY() * ratioY;
            
            if (newX + furniture.getDimension().getWidth() > newWidth) {
                newX = newWidth - furniture.getDimension().getWidth();
            }
            if (newY + furniture.getDimension().getLenght() > newHeight) {
                newY = newHeight - furniture.getDimension().getLenght();
            }
            
            state.newPosition = new Position(newX, newY);
            state.newDimension = new Dimension(furniture.getDimension().getLenght(), furniture.getDimension().getWidth());
            
            furniture.setPosition(state.newPosition);
        }
        
        for (int i = 0; i < room.getHeatingElementsList().size(); i++) {
            HeatingElement element = room.getHeatingElementsList().get(i);
            HeatingElementState state = heatingElementStates.get(i);
            
            element.updateAnchors(oldWidth, oldHeight);
            element.adaptToRoomResize(oldWidth, oldHeight, newWidth, newHeight);
            
            state.newPosition = new Position(element.getPosition().getX(), element.getPosition().getY());
            state.newDimension = new Dimension(element.getDimension().getLenght(), element.getDimension().getWidth());
        }
        
        for (Thermostat thermostat : room.getThermostatsList()) {
            // Recalculer la position en fonction du mur (pas de adaptation spéciale nécessaire)
            float[] posData = room.calculateThermostatPositionOnWall(
                thermostat.getWallId(), 
                thermostat.getDistanceOnWall()
            );
            thermostat.setPosition(new Position(posData[0], posData[1]));
        }
        
        roomDimensions.setWidth(newWidth);
        roomDimensions.setHeight(newHeight);
        List<Position> rectDims = new ArrayList<>();
        rectDims.add(new Position(newWidth, newHeight));
        room.setDimensions(rectDims);
        room.autoRegenerateHeatingWireIfPossible();
    }

    @Override
    public void undo() {
        for (FurnitureState state : furnitureStates) {
            for (Furniture furniture : room.getFurnitureList()) {
                if (furniture.getId() == state.id) {
                    furniture.setPosition(state.oldPosition);
                    furniture.setDimension(state.oldDimension);
                    break;
                }
            }
        }
        
        for (HeatingElementState state : heatingElementStates) {
            for (HeatingElement element : room.getHeatingElementsList()) {
                if (element.getId() == state.id) {
                    element.setPosition(state.oldPosition);
                    element.setDimension(state.oldDimension);
                    element.updateAnchors(oldWidth, oldHeight);
                    break;
                }
            }
        }
        
        for (ThermostatState state : thermostatStates) {
            for (Thermostat thermostat : room.getThermostatsList()) {
                if (thermostat.getId() == state.id) {
                    thermostat.setPosition(state.oldPosition);
                    thermostat.setDistanceOnWall(state.oldDistanceOnWall);
                    break;
                }
            }
        }
        
        roomDimensions.setWidth(oldWidth);
        roomDimensions.setHeight(oldHeight);

        List<Position> rectDims = new ArrayList<>();
        rectDims.add(new Position(oldWidth, oldHeight));
        room.setDimensions(rectDims);

        room.autoRegenerateHeatingWireIfPossible();
    }
}
