package ca.ulaval.glo2004.domain.commands;

/**
 * Interface pour le pattern Command permettant l'implémentation Undo/Redo
 */
public interface Command {
    /**
     * Exécute la commande
     */
    void execute();
    
    /**
     * Annule la commande
     */
    void undo();
}
