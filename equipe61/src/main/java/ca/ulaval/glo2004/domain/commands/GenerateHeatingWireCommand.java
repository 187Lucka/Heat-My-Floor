package ca.ulaval.glo2004.domain.commands;

import java.util.List;

import ca.ulaval.glo2004.domain.HeatingWire;
import ca.ulaval.glo2004.domain.Intersection;
import ca.ulaval.glo2004.domain.Room;

/**
 * Commande pour générer automatiquement le fil chauffant.
 * Permet d'annuler la génération du fil (undo).
 */
public class GenerateHeatingWireCommand implements Command {
    private final Room room;
    private final float maxLength;
    
    // Sauvegarde de l'ancien fil (peut être null si aucun fil n'existait)
    private HeatingWire oldWire;
    
    public GenerateHeatingWireCommand(Room room, float maxLength) {
        this.room = room;
        this.maxLength = maxLength;
    }

    @Override
    public void execute() {
        // Sauvegarder l'ancien fil avant de générer le nouveau
        if (oldWire == null) {
            HeatingWire currentWire = (HeatingWire) room.getHeatingWire();
            if (currentWire != null) {
                // Créer une copie profonde du fil existant
                oldWire = new HeatingWire(currentWire.getLength());
                List<Intersection> currentPath = currentWire.getListOfIntersections();
                if (currentPath != null) {
                    for (Intersection inter : currentPath) {
                        if (inter != null && inter.getPosition() != null) {
                            Intersection copy = new Intersection(
                                inter.getId(), 
                                new ca.ulaval.glo2004.utils.Position(
                                    inter.getPosition().getX(), 
                                    inter.getPosition().getY()
                                )
                            );
                            copy.setValid(inter.isValid());
                            oldWire.addIntersection(copy);
                        }
                    }
                }
            }
            // Si oldWire reste null, cela signifie qu'il n'y avait pas de fil avant
        }
        
        // Générer le nouveau fil
        room.generateAutoHeatingWire(maxLength);
    }

    @Override
    public void undo() {
        // Restaurer l'ancien fil (ou supprimer le fil s'il n'y en avait pas avant)
        if (oldWire == null) {
            // Il n'y avait pas de fil avant, on le supprime
            room.setHeatingWire(null);
        } else {
            // Restaurer l'ancien fil
            HeatingWire restoredWire = new HeatingWire(oldWire.getLength());
            for (Intersection inter : oldWire.getListOfIntersections()) {
                if (inter != null) {
                    restoredWire.addIntersection(inter);
                }
            }
            room.setHeatingWire(restoredWire);
        }
    }
}
