package ca.ulaval.glo2004.domain.commands;

import ca.ulaval.glo2004.domain.HeatingElement;
import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.Position;

/**
 * Commande pour supprimer un élément chauffant
 */
public class DeleteHeatingElementCommand implements Command {
    private final Room room;
    private final int heatingElementId;
    private HeatingElement deletedElement;

    public DeleteHeatingElementCommand(Room room, int heatingElementId) {
        this.room = room;
        this.heatingElementId = heatingElementId;
    }

    @Override
    public void execute() {
        for (HeatingElement h : room.getHeatingElementsList()) {
            if (h.getId() == heatingElementId) {
                deletedElement = new HeatingElement();
                deletedElement.setId(h.getId());
                deletedElement.setDimension(new Dimension(h.getDimension().getLenght(), h.getDimension().getWidth()));
                deletedElement.setPosition(new Position(h.getPosition().getX(), h.getPosition().getY()));
                break;
            }
        }
        room.getHeatingElementsList().removeIf(h -> h.getId() == heatingElementId);
    }

    @Override
    public void undo() {
        if (deletedElement != null) {
            room.getHeatingElementsList().add(deletedElement);
        }
    }
}