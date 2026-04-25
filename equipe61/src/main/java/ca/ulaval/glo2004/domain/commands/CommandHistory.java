package ca.ulaval.glo2004.domain.commands;

import java.util.Stack;

/**
 * Gestionnaire d'historique pour les commandes Undo/Redo
 */
public class CommandHistory {
    private final Stack<Command> undoStack = new Stack<>();
    private final Stack<Command> redoStack = new Stack<>();

    // callback appelé après chaque changement (execute / undo / redo)
    private final Runnable afterChangeCallback;

    // Constructeur par défaut (compatible avec l’ancien code)
    public CommandHistory() {
        this(null);
    }

    // Nouveau constructeur avec callback
    public CommandHistory(Runnable afterChangeCallback) {
        this.afterChangeCallback = afterChangeCallback;
    }

    private void triggerAfterChange() {
        if (afterChangeCallback != null) {
            afterChangeCallback.run();
        }
    }

    /**
     * Exécute une commande et l'ajoute à l'historique
     */
    public void executeCommand(Command command) {
        command.execute();
        undoStack.push(command);
        redoStack.clear();

        triggerAfterChange();
    }

    /**
     * Vérifie si on peut annuler une action
     */
    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    /**
     * Vérifie si on peut refaire une action
     */
    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /**
     * Annule la dernière commande
     */
    public void undo() {
        if (canUndo()) {
            Command command = undoStack.pop();
            command.undo();
            redoStack.push(command);

            triggerAfterChange();
        }
    }

    /**
     * Refait la dernière commande annulée
     */
    public void redo() {
        if (canRedo()) {
            Command command = redoStack.pop();
            command.execute();
            undoStack.push(command);

            triggerAfterChange();
        }
    }

    /**
     * Efface tout l'historique
     */
    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}
