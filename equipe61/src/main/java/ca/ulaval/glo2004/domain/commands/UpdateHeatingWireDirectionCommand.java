package ca.ulaval.glo2004.domain.commands;

import java.util.ArrayList;
import java.util.List;

import ca.ulaval.glo2004.domain.HeatingWire;
import ca.ulaval.glo2004.domain.Intersection;
import ca.ulaval.glo2004.domain.Room;

/**
 * Commande pour modifier la direction du fil chauffant à partir d'une intersection donnée.
 * Le fil est recalculé à partir de cette intersection avec la nouvelle direction choisie.
 */
public class UpdateHeatingWireDirectionCommand implements Command {
    private final Room room;
    private final int anchorIntersectionId;
    private final int targetIntersectionId;
    
    // Sauvegarde de l'ancien chemin pour undo
    private List<Intersection> oldPath;
    
    public UpdateHeatingWireDirectionCommand(Room room, int anchorIntersectionId, int targetIntersectionId) {
        this.room = room;
        this.anchorIntersectionId = anchorIntersectionId;
        this.targetIntersectionId = targetIntersectionId;
    }

    @Override
    public void execute() {
        HeatingWire wire = (HeatingWire) room.getHeatingWire();
        if (wire == null) {
            System.out.println("[UpdateHeatingWireDirectionCommand] Aucun fil chauffant présent");
            return;
        }
        
        // Sauvegarder l'ancien chemin AVANT la première exécution
        if (oldPath == null) {
            oldPath = new ArrayList<>();
            List<Intersection> currentPath = wire.getListOfIntersections();
            if (currentPath != null) {
                for (Intersection inter : currentPath) {
                    if (inter != null && inter.getPosition() != null) {
                        // Créer une copie profonde de chaque intersection
                        Intersection copy = new Intersection(
                            inter.getId(), 
                            new ca.ulaval.glo2004.utils.Position(
                                inter.getPosition().getX(), 
                                inter.getPosition().getY()
                            )
                        );
                        // Copier aussi l'état de validité si nécessaire
                        copy.setValid(inter.isValid());
                        oldPath.add(copy);
                    }
                }
            }
            System.out.println("[UpdateHeatingWireDirectionCommand] Chemin sauvegardé : " + oldPath.size() + " intersections");
        }
        
        // Recalculer le fil à partir de l'ancre avec la nouvelle direction
        System.out.println("[UpdateHeatingWireDirectionCommand] Appel updateHeatingWireFromPoint");
        boolean success = room.updateHeatingWireFromPoint(anchorIntersectionId, targetIntersectionId);
        if (!success) {
            System.out.println("[UpdateHeatingWireDirectionCommand] Échec de la mise à jour du fil");
        }
    }

    @Override
    public void undo() {
        if (oldPath == null) {
            System.out.println("[UpdateHeatingWireDirectionCommand] Aucun chemin sauvegardé pour undo");
            return;
        }
        
        HeatingWire wire = (HeatingWire) room.getHeatingWire();
        if (wire == null) {
            System.out.println("[UpdateHeatingWireDirectionCommand] Aucun fil chauffant présent pour undo");
            return;
        }
        
        // Restaurer l'ancien chemin
        System.out.println("[UpdateHeatingWireDirectionCommand] Restauration du chemin : " + oldPath.size() + " intersections");
        wire.clearIntersections();
        for (Intersection inter : oldPath) {
            if (inter != null) {
                wire.addIntersection(inter);
            }
        }
    }
}
