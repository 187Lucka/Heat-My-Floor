package ca.ulaval.glo2004.gui;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Point;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.awt.BorderLayout;
import java.awt.Window;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingWorker;

import ca.ulaval.glo2004.domain.Controller;
import ca.ulaval.glo2004.domain.IFurnitureReadOnly;
import ca.ulaval.glo2004.domain.IHeatingElementReadOnly;
import ca.ulaval.glo2004.utils.RoomDimensions;
import ca.ulaval.glo2004.domain.Membrane;
import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.domain.IHeatingWireReadOnly;
import ca.ulaval.glo2004.domain.Intersection;
import ca.ulaval.glo2004.utils.Position;

public class MainWindow extends javax.swing.JFrame {
    private Controller controller;
    private int currentRoomId = 0;
    private int selectedRoomId = -1;
    private int selectedHeatingElementId = -1;
    private int selectedDrainFurnitureId = -1;

    private DrawingPanel drawingPanel;
    private EditPanel editionPanel;

    private javax.swing.JLabel coordinatesLabel;

    public Point actualMousePoint = new Point();
    public Point delta = new Point();
    private ApplicationMode actualMode;

    private boolean irregularRoomCreationMode = false;
    private boolean irregularRoomEditMode = false;

    public enum ApplicationMode {
        SELECT, ADD
    }

    public MainWindow() {
        initComponents();
        controller = new Controller();

        setupCustomPanels();
        setupButtons();
    }

    private void setupCustomPanels() {
        drawingPanel = new DrawingPanel(this);
        jSplitPane1.setRightComponent(drawingPanel);

        editionPanel = new EditPanel(this);

        javax.swing.JScrollPane editionScrollPane = new javax.swing.JScrollPane(editionPanel);
        editionScrollPane.setBorder(null);
        editionScrollPane.setHorizontalScrollBarPolicy(
                javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        editionScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        jSplitPane1.setLeftComponent(editionScrollPane);

        coordinatesLabel = new javax.swing.JLabel("Position: (0.0, 0.0) pouces");
        coordinatesLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(5, 10, 5, 10));
        coordinatesLabel.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
        mainPanel.add(coordinatesLabel, java.awt.BorderLayout.SOUTH);

        jSplitPane1.revalidate();
        jSplitPane1.repaint();
    }

    /**
     * Configures the toolbar buttons
     */
    private void setupButtons() {
        newRoomButton.addActionListener(e -> {
            createNewRoom();
        });

        newProjectButton.addActionListener(e -> {
            createNewProject();
        });

        openProjectButton.addActionListener(e -> {
            openProject();
        });

        saveButton.addActionListener(e -> {
            saveProject();
        });

        exportButton.addActionListener(e -> {
            exportPNG();
        });

        zoomInButton.addActionListener(e -> {
            drawingPanel.setScale(drawingPanel.getScale() * 1.2f);
        });

        zoomOutButton.addActionListener(e -> {
            drawingPanel.setScale(drawingPanel.getScale() / 1.2f);
        });

        trashButton.addActionListener(e -> {
            if (selectedHeatingElementId != -1) {
                deleteHeatingElementSelect();
            } else if (selectedRoomId != -1) {
                deleteFurnitureSelect();
            } else {
                javax.swing.JOptionPane.showMessageDialog(this,
                        "Veuillez d'abord sélectionner un meuble ou un élément chauffant",
                        "Information",
                        javax.swing.JOptionPane.INFORMATION_MESSAGE);
            }
        });

        undoButton.addActionListener(e -> {
            if (controller.canUndo()) {
                controller.undo();
                refreshDisplay();
                if (editionPanel != null) {
                    editionPanel.updateFurnitureInfo();
                }
            }
        });

        redoButton.addActionListener(e -> {
            if (controller.canRedo()) {
                controller.redo();
                refreshDisplay();
                if (editionPanel != null) {
                    editionPanel.updateFurnitureInfo();
                }
            }
        });

        javax.swing.Timer timer = new javax.swing.Timer(100, e -> updateUndoRedoButtons());
        timer.start();
    }

    /**
     * Met à jour l'état des boutons Undo/Redo
     */
    private void updateUndoRedoButtons() {
        undoButton.setEnabled(controller.canUndo());
        redoButton.setEnabled(controller.canRedo());
    }

    // ========== Gestion des pièces irrégulières ==========

    private void finishIrregularRoom() {
        if (!controller.isRoomIrregular(currentRoomId)) {
            return;
        }

        List<ca.ulaval.glo2004.utils.Position> points = controller.getRoomPolygonPoints(currentRoomId);
        if (points.size() < 3) {
            if (editionPanel != null) {
                editionPanel.setInfoMessage(
                        "<html><font color='red'>La pièce doit avoir au moins 3 points pour être valide.</font></html>");
            }
            return;
        }

        // ✅ Finaliser et normaliser le polygone UNIQUEMENT ICI
        controller.finalizeIrregularRoom(currentRoomId);

        irregularRoomCreationMode = false;
        irregularRoomEditMode = false;

        // ✅ Centrer la vue sur la pièce normalisée
        if (drawingPanel != null) {
            drawingPanel.centerViewOnRoom();
        }

        refreshDisplay();

        // Message de succès
        if (editionPanel != null) {
            editionPanel.setInfoMessage("<html><font color='green'>Pièce irrégulière créée avec succès!</font></html>");
        }
    }

    /**
     * Termine l'édition de la pièce irrégulière depuis le panneau
     */
    public void finishIrregularRoomFromPanel() {
        finishIrregularRoom();
    }

    public boolean isInIrregularRoomCreationMode() {
        return irregularRoomCreationMode;
    }

    public boolean isInIrregularRoomEditMode() {
        return irregularRoomEditMode;
    }

    public boolean isRoomIrregular() {
        return controller.isRoomIrregular(currentRoomId);
    }

    /**
     * Vérifie si un point du polygone peut être déplacé
     */
    public boolean canMovePolygonPoint(int pointIndex, float newX, float newY) {
        return controller.canMovePolygonPoint(currentRoomId, pointIndex, newX, newY);
    }

    public void addPolygonPoint(float x, float y) {
        controller.addRoomPoint(currentRoomId, x, y);
        refreshDisplay();
    }

    public List<ca.ulaval.glo2004.utils.Position> getRoomPolygonPoints() {
        return controller.getRoomPolygonPoints(currentRoomId);
    }

    public int selectPolygonPoint(float x, float y) {
        float threshold = 10.0f / drawingPanel.getScale();
        return controller.selectRoomPoint(currentRoomId, x, y, threshold);
    }

    public void updatePolygonPointNoHistory(int pointIndex, float x, float y) {
        controller.updateRoomPointNoHistory(currentRoomId, pointIndex, x, y);
        refreshDisplay();
    }

    public void recordPolygonPointUpdate(int pointIndex, float oldX, float oldY, float newX, float newY) {
        controller.updateRoomPoint(currentRoomId, pointIndex, newX, newY);
        refreshDisplay();
    }

    public void toggleIrregularRoomModeFromPanel() {
        controller.toggleRoomMode(currentRoomId);
        boolean isIrregular = controller.isRoomIrregular(currentRoomId);

        if (isIrregular) {
            irregularRoomCreationMode = true;
            irregularRoomEditMode = true;
        } else {
            irregularRoomCreationMode = false;
            irregularRoomEditMode = false;
        }

        refreshDisplay();
    }

    /**
     * Active/désactive le mode édition pour pièce irrégulière
     */
    public void toggleIrregularEditMode() {
        irregularRoomEditMode = !irregularRoomEditMode;
        editionPanel.updateRoomModeUI();
        drawingPanel.repaint();
    }

    /**
     * Récupère les limites de la boîte englobante du polygone
     */
    public float[] getRoomPolygonBounds() {
        if (controller == null)
            return null;
        return controller.getRoomPolygonBounds(currentRoomId);
    }

    /**
     * Redimensionne une pièce irrégulière proportionnellement
     */
    public boolean resizeIrregularRoom(float scaleX, float scaleY) {
        if (controller == null)
            return false;
        boolean result = controller.scaleIrregularRoom(currentRoomId, scaleX, scaleY);
        refreshDisplay();
        return result;
    }

    /**
     * Redimensionne une pièce irrégulière en fonction d'un drag
     */
    public boolean resizeIrregularRoomFromDrag(float startX, float startY,
            float endX, float endY, int corner) {
        if (controller == null)
            return false;
        boolean result = controller.scaleIrregularRoomFromDrag(
                currentRoomId, startX, startY, endX, endY, corner);
        refreshDisplay();
        return result;
    }

    /**
     * Trouve le mur le plus proche pour un élément chauffant
     */
    public ca.ulaval.glo2004.domain.Room.WallSegment findClosestWallForHeatingElement(
            float clickX, float clickY, float elementWidth, float elementDepth) {
        return controller.findClosestWallForHeatingElement(currentRoomId, clickX, clickY, elementWidth, elementDepth);
    }

    /**
     * Trouve le mur du polygone le plus proche pour un thermostat
     */
    public ca.ulaval.glo2004.domain.Room.ThermostatWallInfo findClosestWallForThermostat(
            float mouseX, float mouseY) {
        return controller.findClosestWallForThermostat(currentRoomId, mouseX, mouseY);
    }

    /**
     * Calcule la position le long d'un mur donné
     */
    public ca.ulaval.glo2004.utils.Position calculatePositionAlongWall(
            ca.ulaval.glo2004.domain.Room.WallSegment wall,
            float mouseX, float mouseY, float elementWidth, float elementDepth) {
        return controller.calculatePositionAlongWall(currentRoomId, wall, mouseX, mouseY, elementWidth, elementDepth);
    }

    /**
     * Édite un élément chauffant avec rotation, sans historique (pour drag continu)
     */
    public void editHeatingElementWithRotationNoHistory(float width, float length,
            float posX, float posY, float rotation) {
        controller.editHeatingElementWithRotationNoHistory(currentRoomId, selectedHeatingElementId,
                width, length, posX, posY, rotation);
        drawingPanel.repaint();
    }

    /**
     * Affiche un message d'erreur dans l'onglet Chauffage
     */
    public void showHeatingElementError(String message) {
        editionPanel.setHeatingErrorMessage("<html><font color='red'>" + message + "</font></html>");
    }

    /**
     * Efface le message d'erreur dans l'onglet Chauffage
     */
    public void clearHeatingElementError() {
        editionPanel.setHeatingErrorMessage("");
    }

    /**
     * Valide qu'un élément chauffant avec rotation reste entièrement dans la pièce
     */
    public boolean validateHeatingElementPosition(float x, float y, float width, float depth, float rotation) {
        return controller.validateHeatingElementPosition(currentRoomId, x, y, width, depth, rotation);
    }

    // ========== Gestion des pièces et des projets ==========

    private void createNewRoom() {
        javax.swing.JTextField widthField = new javax.swing.JTextField("400", 10);
        javax.swing.JTextField heightField = new javax.swing.JTextField("300", 10);
        javax.swing.JCheckBox irregularCheckBox = new javax.swing.JCheckBox("Créer une pièce irrégulière (polygone)");

        javax.swing.JPanel panel = new javax.swing.JPanel(new java.awt.GridLayout(3, 2, 5, 5));
        panel.add(new javax.swing.JLabel("Largeur (pouces):"));
        panel.add(widthField);
        panel.add(new javax.swing.JLabel("Hauteur (pouces):"));
        panel.add(heightField);
        panel.add(irregularCheckBox);
        panel.add(new javax.swing.JLabel(""));

        irregularCheckBox.addActionListener(e -> {
            boolean isIrregular = irregularCheckBox.isSelected();
            widthField.setEnabled(!isIrregular);
            heightField.setEnabled(!isIrregular);
            if (isIrregular) {
                widthField.setText("(Définir avec le polygone)");
                heightField.setText("(Définir avec le polygone)");
            } else {
                widthField.setText("400");
                heightField.setText("300");
            }
        });

        int result = javax.swing.JOptionPane.showConfirmDialog(this, panel,
                "Nouvelle Pièce", javax.swing.JOptionPane.OK_CANCEL_OPTION);

        if (result == javax.swing.JOptionPane.OK_OPTION) {
            if (irregularCheckBox.isSelected()) {
                int newRoomId = controller.createNewRoom(400.0f, 300.0f); // Dimensions temporaires
                currentRoomId = newRoomId;
                selectedRoomId = -1;
                selectedHeatingElementId = -1;

                controller.toggleRoomMode(currentRoomId);
                irregularRoomCreationMode = true;
                irregularRoomEditMode = true;

                // ✅ Ouvrir automatiquement l'onglet "Pièce"
                if (editionPanel != null) {
                    editionPanel.switchToPieceTab();
                }

                refreshDisplay();
                if (editionPanel != null) {
                    editionPanel.setInfoMessage(
                            "<html>Nouvelle pièce irrégulière créée. Cliquez sur le panneau pour placer les points du polygone (min 3 points).<br/>Cliquez sur '✓ Terminer l'édition' quand vous avez terminé.</html>");
                }
            } else {
                try {
                    float width = Float.parseFloat(widthField.getText());
                    float height = Float.parseFloat(heightField.getText());

                    if (width > 0 && height > 0) {
                        int newRoomId = controller.createNewRoom(width, height);
                        currentRoomId = newRoomId;
                        selectedRoomId = -1;
                        selectedHeatingElementId = -1;

                        irregularRoomCreationMode = false;
                        irregularRoomEditMode = false;

                        refreshDisplay();

                        // Mettre à jour la liste des murs

                        javax.swing.JOptionPane.showMessageDialog(this,
                                "Nouvelle pièce créée avec succès!",
                                "Succès",
                                javax.swing.JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        javax.swing.JOptionPane.showMessageDialog(this,
                                "Les dimensions doivent être positives",
                                "Erreur",
                                javax.swing.JOptionPane.ERROR_MESSAGE);
                    }
                } catch (NumberFormatException ex) {
                    javax.swing.JOptionPane.showMessageDialog(this,
                            "Veuillez entrer des valeurs numériques valides",
                            "Erreur",
                            javax.swing.JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private void createNewProject() {
        int response = javax.swing.JOptionPane.showConfirmDialog(this,
                "Créer un nouveau projet effacera toutes les modifications non sauvegardées.\nContinuer?",
                "Nouveau Projet",
                javax.swing.JOptionPane.YES_NO_OPTION,
                javax.swing.JOptionPane.WARNING_MESSAGE);

        if (response == javax.swing.JOptionPane.YES_OPTION) {
            controller.createNewProject();
            currentRoomId = 0;
            selectedRoomId = -1;
            selectedHeatingElementId = -1;

            irregularRoomCreationMode = false;
            irregularRoomEditMode = false;

            refreshDisplay();
            if (editionPanel != null) {
                editionPanel.updateFurnitureInfo();
            }
            javax.swing.JOptionPane.showMessageDialog(this,
                    "Nouveau projet créé avec succès!",
                    "Succès",
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void openProject() {
        javax.swing.JFileChooser fileChooser = new javax.swing.JFileChooser();
        fileChooser.setDialogTitle("Ouvrir un Projet");
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Fichiers projet (*.hmf)", "hmf"));

        int result = fileChooser.showOpenDialog(this);

        if (result == javax.swing.JFileChooser.APPROVE_OPTION) {
            java.io.File selectedFile = fileChooser.getSelectedFile();

            boolean success = controller.loadProject(selectedFile.getAbsolutePath());

            if (success) {
                int roomCount = controller.getRoomCount();
                currentRoomId = roomCount > 0 ? roomCount - 1 : 0;
                selectedRoomId = -1;
                selectedHeatingElementId = -1;

                boolean isIrregular = controller.isRoomIrregular(currentRoomId);
                irregularRoomCreationMode = false;
                irregularRoomEditMode = isIrregular;

                refreshDisplay();
                if (editionPanel != null) {
                    editionPanel.updateFurnitureInfo();
                }
                javax.swing.JOptionPane.showMessageDialog(this,
                        "Projet ouvert avec succès!",
                        "Succès",
                        javax.swing.JOptionPane.INFORMATION_MESSAGE);
            } else {
                javax.swing.JOptionPane.showMessageDialog(this,
                        "Erreur lors de l'ouverture du projet",
                        "Erreur",
                        javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void saveProject() {
        javax.swing.JFileChooser fileChooser = new javax.swing.JFileChooser();
        fileChooser.setDialogTitle("Sauvegarder le Projet");
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Fichiers projet (*.hmf)", "hmf"));

        String defaultName = "projet_" + System.currentTimeMillis() + ".hmf";
        fileChooser.setSelectedFile(new java.io.File(defaultName));

        int result = fileChooser.showSaveDialog(this);

        if (result == javax.swing.JFileChooser.APPROVE_OPTION) {
            java.io.File fileToSave = fileChooser.getSelectedFile();

            if (!fileToSave.getName().toLowerCase().endsWith(".hmf")) {
                fileToSave = new java.io.File(fileToSave.getAbsolutePath() + ".hmf");
            }

            boolean success = controller.saveProject(fileToSave.getAbsolutePath());

            if (success) {
                javax.swing.JOptionPane.showMessageDialog(this,
                        "Projet sauvegardé avec succès!",
                        "Succès",
                        javax.swing.JOptionPane.INFORMATION_MESSAGE);
            } else {
                javax.swing.JOptionPane.showMessageDialog(this,
                        "Erreur lors de la sauvegarde du projet",
                        "Erreur",
                        javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ========== Methods of interacting with the controller ==========
    public boolean addFurniture(String type, float width, float depth, float x, float y) {
        int furnitureId;

        // Sanitaires => drain au centre
        if ("Toilette".equals(type) || "Douche".equals(type) ||
                "Bain".equals(type) || "Vanite".equals(type)) {

            furnitureId = controller.addFurnitureWithCenterDrain(
                    currentRoomId, type, width, depth, x, y);
        } else {
            // autres meubles : pas de drain
            furnitureId = controller.addFurnitureWithoutDrain(
                    currentRoomId, type, width, depth, x, y);
        }

        if (furnitureId != -1) {
            System.out.println("Meuble ajouté avec ID: " + furnitureId);
            refreshDisplay();
            return true;
        } else {
            System.out.println("Erreur lors de l'ajout du meuble - collision détectée");
            return false;
        }
    }

    public int getSelectedFurnitureId() {
        return selectedRoomId;
    }

    public float getFurnitureWidth() {
        if (isRoomIrregular()) {
            float[] bounds = controller.getRoomPolygonBounds(currentRoomId);
            if (bounds != null && bounds.length == 4) {
                // bounds = [minX, minY, maxX, maxY]
                return bounds[2] - bounds[0]; // maxX - minX
            }
        }
        RoomDimensions dims = controller.getRoomDimensions(currentRoomId);
        return dims != null ? dims.getWidth() : 400.0f;
    }

    public float getFurnitureHeight() {
        if (isRoomIrregular()) {
            float[] bounds = controller.getRoomPolygonBounds(currentRoomId);
            if (bounds != null && bounds.length == 4) {
                // bounds = [minX, minY, maxX, maxY]
                return bounds[3] - bounds[1]; // maxY - minY
            }
        }
        RoomDimensions dims = controller.getRoomDimensions(currentRoomId);
        return dims != null ? dims.getHeight() : 300.0f;
    }

    /**
     * Retourne le minX de la boîte englobante (toujours 0 car normalisé)
     */
    public float getRoomMinX() {
        return 0.0f;
    }

    /**
     * Retourne le minY de la boîte englobante (toujours 0 car normalisé)
     */
    public float getRoomMinY() {
        return 0.0f;
    }

    /**
     * Retourne la hauteur de référence pour les conversions de coordonnées souris.
     * Utilise une valeur fixe de 600 pouces pour éviter les problèmes lors de la
     * création
     * de pièces irrégulières avec peu de points.
     */
    public float getCoordinateReferenceHeight() {
        if (isRoomIrregular()) {
            // Pour les pièces irrégulières, utiliser une hauteur fixe de référence
            // pour les conversions de coordonnées (600 pouces = 50 pieds)
            return 600.0f;
        }
        RoomDimensions dims = controller.getRoomDimensions(currentRoomId);
        return dims != null ? dims.getHeight() : 300.0f;
    }

    public void editDimensionsPart(float newWidth, float newHeight) {
        if (newWidth <= 0 || newHeight <= 0)
            return;

        RoomDimensions currentDims = controller.getRoomDimensions(currentRoomId);
        if (currentDims == null)
            return;

        float oldWidth = currentDims.getWidth();
        float oldHeight = currentDims.getHeight();

        boolean success = controller.updateRoomDimensions(currentRoomId, newWidth, newHeight, oldWidth, oldHeight);
        if (success) {
            refreshDisplay();
        }
    }

    public void updateMouseCoordinates(float x, float y) {
        if (coordinatesLabel != null) {
            String xFormatted = ca.ulaval.glo2004.utils.ImperialUtils.formatInches(x);
            String yFormatted = ca.ulaval.glo2004.utils.ImperialUtils.formatInches(y);
            coordinatesLabel.setText(String.format("Position: X=%s  Y=%s", xFormatted, yFormatted));
        }
    }

    public IFurnitureReadOnly getFurnitureInfo(int furnitureId) {
        return controller.getFurniture(currentRoomId, furnitureId);
    }

    public List<IFurnitureReadOnly> listFurniture() {
        return controller.getFurnitures(currentRoomId);
    }

    public void editFurnitureSelect(float width, float depth, float x, float y) {
        if (selectedRoomId == -1) {
            System.out.println("Aucun meuble sélectionné");
            return;
        }

        boolean success = controller.updateFurnitureWithoutDrain(currentRoomId, selectedRoomId, width, depth, x, y);
        if (success) {
            System.out.println("Meuble modifié avec succès");
            refreshDisplay();
        } else {
            System.out.println("Erreur lors de la modification");
        }
    }

    public void updateFurnitureType(String type) {
        if (selectedRoomId == -1) {
            System.out.println("Aucun meuble sélectionné");
            return;
        }

        boolean success = controller.updateFurnitureTypeWithoutDrain(currentRoomId, selectedRoomId, type);
        if (success) {
            System.out.println("Type de meuble modifié avec succès");
            refreshDisplay();
        } else {
            System.out.println("Erreur lors de la modification du type");
        }
    }

    /**
     * Modifie un meuble pendant le drag (sans enregistrer dans l'historique)
     */
    public void editFurnitureSelectNoHistory(float width, float depth, float x, float y) {
        if (selectedRoomId == -1) {
            return;
        }

        boolean success = controller.updateFurnitureNoHistory(currentRoomId, selectedRoomId, width, depth, x, y);
        if (success) {
            refreshDisplay();
        }
    }

    /**
     * Enregistre une modification de meuble avec anciennes et nouvelles valeurs
     * (pour le drag)
     */
    public void recordFurnitureUpdate(float oldWidth, float oldDepth, float oldX, float oldY, float newWidth,
            float newDepth, float newX, float newY) {
        if (selectedRoomId == -1) {
            return;
        }

        boolean success = controller.recordFurnitureUpdate(currentRoomId, selectedRoomId, oldWidth, oldDepth, oldX,
                oldY, newWidth, newDepth, newX, newY);
        if (success) {
            refreshDisplay();
        }
    }

    public void deleteFurnitureSelect() {
        if (selectedRoomId == -1) {
            System.out.println("Aucun meuble sélectionné");
            return;
        }

        boolean success = controller.deleteFurnitureWithoutDrain(currentRoomId, selectedRoomId);
        if (success) {
            System.out.println("Meuble supprimé avec succès");
            selectedRoomId = -1;
            refreshDisplay();

            if (editionPanel != null)
                editionPanel.updateFurnitureInfo();
        } else {
            System.out.println("Erreur lors de la suppression");
        }
    }

    public int getSelectedDrainFurnitureId() {
        return selectedDrainFurnitureId;
    }

    public void selectFurniture(float x, float y) {
        exitHeatingWireEditMode();
        selectedRoomId = controller.selectFurnitureWithoutDrain(currentRoomId, x, y);
        if (selectedRoomId != -1) {
            System.out.println("Meuble sélectionné: " + selectedRoomId);
            selectedHeatingElementId = -1;
            displayFurnitureInfoSelected();
        } else {
            System.out.println("Aucun meuble à cette position");
            selectedRoomId = -1;
        }

        if (editionPanel != null)
            editionPanel.updateFurnitureInfo();
    }

    public void selectDrainForFurniture(int furnitureId) {
        this.selectedDrainFurnitureId = furnitureId;
        this.selectedRoomId = furnitureId;
        this.selectedHeatingElementId = -1;

        System.out.println("[MainWindow.selectDrainForFurniture] drain du meuble " + furnitureId + " sélectionné");

        if (editionPanel != null) {
            editionPanel.updateFurnitureInfo();
        }
    }

    public void moveDrainInsideFurniture(int furnitureId, float newWorldX, float newWorldY) {
        IFurnitureReadOnly f = getFurnitureInfo(furnitureId);
        if (f == null || !f.getIsDrain()) {
            return;
        }

        // coords monde -> coords locales dans le meuble
        float localX = newWorldX - f.getPosition().getX();
        float localY = newWorldY - f.getPosition().getY();

        // Utiliser le diamètre actuel du drain
        Float diameter = f.getDrainDiameter();
        if (diameter == null)
            diameter = 2.0f;

        boolean ok = controller.updateFurnitureDrainPosition(currentRoomId, furnitureId, localX, localY, diameter);
        if (ok) {
            refreshDisplay();
        }
    }

    /**
     * Modifie la position du drain sans enregistrer dans l'historique (pour le
     * drag)
     */
    public void moveDrainInsideFurnitureNoHistory(int furnitureId, float newWorldX, float newWorldY) {
        IFurnitureReadOnly f = getFurnitureInfo(furnitureId);
        if (f == null || !f.getIsDrain()) {
            return;
        }

        // coords monde -> coords locales dans le meuble
        float localX = newWorldX - f.getPosition().getX();
        float localY = newWorldY - f.getPosition().getY();

        // Utiliser le diamètre actuel du drain
        Float diameter = f.getDrainDiameter();
        if (diameter == null)
            diameter = 2.0f;

        boolean ok = controller.updateFurnitureDrainPositionNoHistory(currentRoomId, furnitureId, localX, localY,
                diameter);
        if (ok) {
            refreshDisplay();
        }
    }

    /**
     * Enregistre une commande de modification du drain avec anciennes et nouvelles
     * valeurs (pour le drag)
     */
    public void recordDrainUpdate(int furnitureId, float oldLocalX, float oldLocalY, float newLocalX, float newLocalY) {
        boolean success = controller.recordDrainUpdate(currentRoomId, furnitureId, oldLocalX, oldLocalY, newLocalX,
                newLocalY);
        if (success) {
            refreshDisplay();
        }
    }

    public boolean updateFurnitureDrainPosition(float newLocalX, float newLocalY, float diameter) {
        if (selectedRoomId == -1) {
            System.out.println("Aucun meuble sélectionné");
            return false;
        }

        boolean success = controller.updateFurnitureDrainPosition(currentRoomId, selectedRoomId, newLocalX, newLocalY,
                diameter);
        if (success) {
            System.out.println("Drain modifié avec succès");
            refreshDisplay();
        } else {
            System.out.println("Erreur lors de la modification du drain");
        }
        return success;
    }

    private void displayFurnitureInfoSelected() {
        IFurnitureReadOnly room = getFurnitureInfo(selectedRoomId);
        if (room != null) {
            System.out.println("Type: " + room.getType());
            System.out.println("Position: (" + room.getPosition().getX() + ", " + room.getPosition().getY() + ")");
            System.out
                    .println("Dimension: " + room.getDimension().getWidth() + " x " + room.getDimension().getLenght());
        }
    }

    // ========== Méthodes pour les éléments chauffants ==========

    public boolean addHeatingElement(float width, float depth, float x, float y) {
        int elementId = controller.addHeatingElement(currentRoomId, width, depth, x, y);
        if (elementId != -1) {
            System.out.println("Élément chauffant ajouté avec ID: " + elementId);
            refreshDisplay();
            return true;
        } else {
            System.out.println("Erreur lors de l'ajout de l'élément chauffant");
            return false;
        }
    }

    /**
     * Ajoute un élément chauffant sur un mur spécifique
     */
    public void addHeatingElementOnWall(float width, float depth, int wallId, float distanceOnWall) {
        int elementId = controller.addHeatingElementOnWall(currentRoomId, width, depth, wallId, distanceOnWall);
        if (elementId != -1) {
            System.out.println("Élément chauffant ajouté avec ID: " + elementId + " sur le mur " + wallId);
            refreshDisplay();
            if (editionPanel != null) {
                editionPanel.updateElementInfo();
            }
        } else {
            System.out.println("Erreur lors de l'ajout de l'élément chauffant sur le mur");
        }
    }

    public int getSelectedHeatingElementId() {
        return selectedHeatingElementId;
    }

    public IHeatingElementReadOnly getHeatingElementInfo(int elementId) {
        return controller.getHeatingElement(currentRoomId, elementId);
    }

    public List<IHeatingElementReadOnly> listHeatingElements() {
        return controller.getHeatingElements(currentRoomId);
    }

    public void editHeatingElementSelect(float width, float depth, float x, float y) {
        if (selectedHeatingElementId == -1) {
            System.out.println("Aucun élément chauffant sélectionné");
            return;
        }

        boolean success = controller.updateHeatingElement(currentRoomId, selectedHeatingElementId, width, depth, x, y);
        if (success) {
            System.out.println("Élément chauffant modifié avec succès");
            refreshDisplay();
        } else {
            System.out.println("Erreur lors de la modification");
        }
    }

    /**
     * Modifie un élément chauffant en le plaçant sur un mur spécifique
     */
    public void editHeatingElementOnWall(float width, float depth, int wallId, float distanceOnWall) {
        if (selectedHeatingElementId == -1) {
            System.out.println("Aucun élément chauffant sélectionné");
            return;
        }

        boolean success = controller.updateHeatingElementOnWall(currentRoomId, selectedHeatingElementId,
                width, depth, wallId, distanceOnWall);
        if (success) {
            System.out.println("Élément chauffant modifié avec succès sur le mur " + wallId);
            refreshDisplay();
            if (editionPanel != null) {
                editionPanel.updateElementInfo();
            }
        } else {
            System.out.println("Erreur lors de la modification");
        }
    }

    public void editHeatingElementSelectNoHistory(float width, float depth, float x, float y) {
        if (selectedHeatingElementId == -1) {
            return;
        }

        boolean success = controller.updateHeatingElementNoHistory(currentRoomId, selectedHeatingElementId, width,
                depth, x, y);
        if (success) {
            refreshDisplay();
        }
    }

    public void recordHeatingElementUpdate(float oldWidth, float oldDepth, float oldX, float oldY, float newWidth,
            float newDepth, float newX, float newY) {
        if (selectedHeatingElementId == -1) {
            return;
        }

        boolean success = controller.recordHeatingElementUpdate(currentRoomId, selectedHeatingElementId, oldWidth,
                oldDepth, oldX, oldY, newWidth, newDepth, newX, newY);
        if (success) {
            refreshDisplay();
        }
    }

    public void deleteHeatingElementSelect() {
        if (selectedHeatingElementId == -1) {
            System.out.println("Aucun élément chauffant sélectionné");
            return;
        }

        boolean success = controller.deleteHeatingElement(currentRoomId, selectedHeatingElementId);
        if (success) {
            System.out.println("Élément chauffant supprimé avec succès");
            selectedHeatingElementId = -1;
            refreshDisplay();

            if (editionPanel != null)
                editionPanel.updateElementInfo();
        } else {
            System.out.println("Erreur lors de la suppression");
        }
    }

    public void selectHeatingElement(float x, float y) {
        exitHeatingWireEditMode();
        selectedHeatingElementId = controller.selectHeatingElement(currentRoomId, x, y);
        if (selectedHeatingElementId != -1) {
            System.out.println("Élément chauffant sélectionné: " + selectedHeatingElementId);
            selectedRoomId = -1; // Désélectionner le meuble
            displayHeatingElementInfoSelected();
        } else {
            selectedHeatingElementId = -1;
        }

        if (editionPanel != null)
            editionPanel.updateElementInfo();
    }

    private void displayHeatingElementInfoSelected() {
        IHeatingElementReadOnly element = getHeatingElementInfo(selectedHeatingElementId);
        if (element != null) {
            System.out
                    .println("Position: (" + element.getPosition().getX() + ", " + element.getPosition().getY() + ")");
            System.out.println(
                    "Dimension: " + element.getDimension().getWidth() + " x " + element.getDimension().getLenght());
        }
    }
    // ========== Méthodes pour les fils chauffants ==========

    public void startManualHeatingWireEdition() {
        System.out.println("TODO: activer le mode d'édition manuelle du fil chauffant pour la pièce " + currentRoomId);
        // plus tard : controller.startManualHeatingWireEdition(currentRoomId);
        // plus tard : basculer DrawingPanel en mode édition de fil
    }

    // ======================================================================
    // Surcharges pour recevoir les valeurs venant de EditPanel
    // ======================================================================

    /**
     * Génération automatique du fil chauffant avec des paramètres
     * (espacement de la membrane et longueur du fil en pouces).
     */
    public void generateHeatingWire(float spacingInInches, float wireLengthInInches) {
        // Dialog de chargement
        LoadingDialog dialog = new LoadingDialog(this, "Calcul du fil chauffant…");

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                controller.generateMembrane(currentRoomId, spacingInInches);
                return controller.generateAutoHeatingWire(currentRoomId, wireLengthInInches);
            }

            @Override
            protected void done() {
                dialog.dispose();

                boolean ok = false;
                try {
                    ok = get();
                } catch (Exception e) {
                    ok = false;
                    System.out.println("[MainWindow] Erreur génération fil: " + e.getMessage());
                }

                if (!ok) {
                    if (editionPanel != null) {
                        editionPanel.showHeatingWireError("Le fil est trop long pour être généré.");
                    }
                } else {
                    if (editionPanel != null) {
                        editionPanel.clearHeatingWireError();
                    }
                }

                refreshDisplay();
            }
        };

        worker.execute();

        dialog.setVisible(true);
    }

    /**
     * Édition "manuelle" du fil chauffant avec les mêmes paramètres.
     * Pour l'instant, on utilise la même logique que generateHeatingWire,
     * tu adapteras plus tard si tu veux un vrai mode interactif.
     */
    public void editHeatingWireManually(float spacingInInches, float wireLengthInInches) {
        // 1) On NE REGENERE PAS le fil ici.
        // On s'assure juste d'avoir une membrane, sinon on la génère une fois.

        Membrane membrane = getCurrentMembrane(); // déjà utilisé par DrawingPanel
        IHeatingWireReadOnly wire = getCurrentHeatingWire();

        // Si aucune membrane, on la génère (sinon le mode édition n'a rien sur quoi
        // cliquer)
        if (membrane == null) {
            controller.generateMembrane(currentRoomId, spacingInInches);
            membrane = getCurrentMembrane();
        } else {
            // Si l’utilisateur change l'espacement alors qu’un fil existe déjà,
            // on refuse (sinon les points ne correspondront plus à la grille)
            float currentSpacing = membrane.getSpacing();
            if (Math.abs(currentSpacing - spacingInInches) > 0.001f) {
                if (wire != null && wire.getListOfIntersections() != null && !wire.getListOfIntersections().isEmpty()) {
                    if (editionPanel != null) {
                        editionPanel.showHeatingWireError(
                                "Impossible de changer l'espacement en mode manuel tant qu'un fil existe. " +
                                        "Veuillez d'abord reset le fil (ou garder le même espacement).");
                    }
                    // On active quand même l'édition du fil existant
                    drawingPanel.setHeatingWireEditMode(true);
                    refreshDisplay();
                    return;
                }

                // Pas de fil -> OK de régénérer la membrane
                controller.generateMembrane(currentRoomId, spacingInInches);
            }
        }

        // 2) Activation du mode édition manuelle (système en 2 clics)
        drawingPanel.setHeatingWireEditMode(true);  // Active l'affichage de la membrane
        drawingPanel.setManualEditMode(true);       // Active le mode manuel (2 clics)
        controller.setManualWireEditMode(currentRoomId, true);  // Désactive la régénération auto

        if (editionPanel != null)
            editionPanel.clearHeatingWireError();
        refreshDisplay();
    }

    public void refreshDisplay() {
        if (drawingPanel != null)
            drawingPanel.repaint();
        if (editionPanel != null)
            editionPanel.updateFurnitureInfo();

        editionPanel.updateRoomModeUI();

        drawingPanel.repaint();
    }

    private void exportPNG() {
        if (drawingPanel == null)
            return;

        javax.swing.JFileChooser fileChooser = new javax.swing.JFileChooser();
        fileChooser.setDialogTitle("Exporter en PNG");
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Images PNG", "png"));

        String defaultName = "piece_" + System.currentTimeMillis() + ".png";
        fileChooser.setSelectedFile(new java.io.File(defaultName));

        int userSelection = fileChooser.showSaveDialog(this);

        if (userSelection == javax.swing.JFileChooser.APPROVE_OPTION) {
            java.io.File fileToSave = fileChooser.getSelectedFile();

            if (!fileToSave.getName().toLowerCase().endsWith(".png")) {
                fileToSave = new java.io.File(fileToSave.getAbsolutePath() + ".png");
            }

            try {
                float scale = drawingPanel.getScale();
                int roomWidth = (int) (getFurnitureWidth() * scale);
                int roomHeight = (int) (getFurnitureHeight() * scale);

                int margin = 20;
                int imageWidth = roomWidth + 2 * margin;
                int imageHeight = roomHeight + 2 * margin;

                java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(
                        imageWidth, imageHeight, java.awt.image.BufferedImage.TYPE_INT_ARGB);

                java.awt.Graphics2D g2d = image.createGraphics();
                g2d.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);

                g2d.setColor(java.awt.Color.WHITE);
                g2d.fillRect(0, 0, imageWidth, imageHeight);

                g2d.setColor(java.awt.Color.BLACK);
                g2d.setStroke(new java.awt.BasicStroke(3));
                g2d.drawRect(margin, margin, roomWidth, roomHeight);

                List<IFurnitureReadOnly> furnitures = listFurniture();
                for (IFurnitureReadOnly furniture : furnitures) {
                    drawFurnitureForExport(g2d, furniture, margin, scale);
                }

                List<IHeatingElementReadOnly> heatingElements = listHeatingElements();
                for (IHeatingElementReadOnly element : heatingElements) {
                    drawHeatingElementForExport(g2d, element, margin, scale);
                }

                // Dessiner les thermostats
                List<ca.ulaval.glo2004.domain.IThermostatReadOnly> thermostats = getThermostats();
                for (ca.ulaval.glo2004.domain.IThermostatReadOnly thermostat : thermostats) {
                    drawThermostatForExport(g2d, thermostat, margin, scale);
                }

                // Dessiner le fil chauffant
                ca.ulaval.glo2004.domain.IHeatingWireReadOnly heatingWire = getCurrentHeatingWire();
                if (heatingWire != null) {
                    drawHeatingWireForExport(g2d, heatingWire, margin, scale);
                }

                g2d.dispose();

                javax.imageio.ImageIO.write(image, "png", fileToSave);

                System.out.println("Image exportée avec succès: " + fileToSave.getAbsolutePath());
                javax.swing.JOptionPane.showMessageDialog(this,
                        "Image exportée avec succès!",
                        "Export réussi",
                        javax.swing.JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                ex.printStackTrace();
                javax.swing.JOptionPane.showMessageDialog(this,
                        "Erreur lors de l'export: " + ex.getMessage(),
                        "Erreur",
                        javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void drawFurnitureForExport(java.awt.Graphics2D g2d, IFurnitureReadOnly furniture, int margin,
            float scale) {
        ca.ulaval.glo2004.utils.Position pos = furniture.getPosition();
        ca.ulaval.glo2004.utils.Dimension dim = furniture.getDimension();

        int screenX = margin + (int) (pos.getX() * scale);
        int screenY = margin + (int) ((getFurnitureHeight() - pos.getY() - dim.getLenght()) * scale);
        int width = (int) (dim.getWidth() * scale);
        int height = (int) (dim.getLenght() * scale);

        java.awt.Color color = getFurnitureColorForExport(furniture.getType().name());
        g2d.setColor(color);
        g2d.fillRect(screenX, screenY, width, height);

        g2d.setColor(java.awt.Color.BLACK);
        g2d.setStroke(new java.awt.BasicStroke(2));
        g2d.drawRect(screenX, screenY, width, height);

        g2d.setColor(java.awt.Color.BLACK);
        g2d.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 12));
        String label = furniture.getType().name();
        java.awt.FontMetrics fm = g2d.getFontMetrics();
        int textWidth = fm.stringWidth(label);
        int textHeight = fm.getHeight();
        g2d.drawString(label, screenX + (width - textWidth) / 2, screenY + (height + textHeight) / 2 - 3);
    }

    private void drawHeatingElementForExport(java.awt.Graphics2D g2d, IHeatingElementReadOnly element, int margin,
            float scale) {
        ca.ulaval.glo2004.utils.Position pos = element.getPosition();
        ca.ulaval.glo2004.utils.Dimension dim = element.getDimension();

        int screenX = margin + (int) (pos.getX() * scale);
        int screenY = margin + (int) ((getFurnitureHeight() - pos.getY() - dim.getLenght()) * scale);
        int width = (int) (dim.getWidth() * scale);
        int height = (int) (dim.getLenght() * scale);

        java.awt.Color fillColor = new java.awt.Color(255, 150, 50, 150);
        g2d.setColor(fillColor);
        g2d.fillRect(screenX, screenY, width, height);

        g2d.setColor(new java.awt.Color(200, 50, 0));
        g2d.setStroke(new java.awt.BasicStroke(2));
        g2d.drawRect(screenX, screenY, width, height);

        g2d.setColor(new java.awt.Color(255, 100, 0));
        g2d.setStroke(new java.awt.BasicStroke(1));
        for (int i = 0; i < 3; i++) {
            int waveY = screenY + (height / 4) * (i + 1);
            g2d.drawLine(screenX + 5, waveY, screenX + width - 5, waveY);
        }

        g2d.setColor(java.awt.Color.BLACK);
        g2d.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 12));
        String label = "CHAUFFANT";
        java.awt.FontMetrics fm = g2d.getFontMetrics();
        int textWidth = fm.stringWidth(label);
        int textHeight = fm.getHeight();
        g2d.drawString(label, screenX + (width - textWidth) / 2, screenY + (height + textHeight) / 2 - 3);
    }

    private java.awt.Color getFurnitureColorForExport(String type) {
        switch (type) {
            case "Placard":
                return new java.awt.Color(200, 200, 150);
            case "Armoire":
                return new java.awt.Color(180, 140, 100);
            case "Douche":
                return new java.awt.Color(150, 200, 255);
            case "Bain":
                return new java.awt.Color(100, 180, 255);
            case "Toilette":
                return new java.awt.Color(255, 230, 200);
            case "Vanite":
                return new java.awt.Color(220, 180, 160);
            default:
                return new java.awt.Color(200, 200, 200);
        }
    }

    private void drawThermostatForExport(java.awt.Graphics2D g2d,
            ca.ulaval.glo2004.domain.IThermostatReadOnly thermostat, int margin, float scale) {
        ca.ulaval.glo2004.utils.Position pos = thermostat.getPosition();

        int screenX = margin + (int) (pos.getX() * scale);
        int screenY = margin + (int) ((getFurnitureHeight() - pos.getY()) * scale);
        int size = 20;

        // Dessiner la ligne d'orientation selon le mur
        int wallId = thermostat.getWallId();
        g2d.setColor(new java.awt.Color(255, 140, 0));
        g2d.setStroke(new java.awt.BasicStroke(3));

        switch (wallId) {
            case 3: // left
                g2d.drawLine(screenX - size / 2, screenY, screenX + 20, screenY);
                break;
            case 1: // right
                g2d.drawLine(screenX + size / 2, screenY, screenX - 20, screenY);
                break;
            case 0: // bottom
                g2d.drawLine(screenX, screenY - size / 2, screenX, screenY + 20);
                break;
            case 2: // top
                g2d.drawLine(screenX, screenY + size / 2, screenX, screenY - 20);
                break;
        }

        // Dessiner le cercle orange
        g2d.setColor(new java.awt.Color(255, 140, 0));
        g2d.fillOval(screenX - size / 2, screenY - size / 2, size, size);

        // Bordure noire
        g2d.setColor(java.awt.Color.BLACK);
        g2d.setStroke(new java.awt.BasicStroke(2));
        g2d.drawOval(screenX - size / 2, screenY - size / 2, size, size);

        // Lettre "T"
        g2d.setColor(java.awt.Color.WHITE);
        g2d.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 14));
        java.awt.FontMetrics fm = g2d.getFontMetrics();
        String symbol = "T";
        int textWidth = fm.stringWidth(symbol);
        int textHeight = fm.getAscent();
        g2d.drawString(symbol, screenX - textWidth / 2, screenY + textHeight / 2 - 2);

        // Label "Thermostat"
        g2d.setColor(java.awt.Color.BLACK);
        g2d.setFont(new java.awt.Font("Arial", java.awt.Font.PLAIN, 10));
        String label = "Thermostat";
        int labelWidth = g2d.getFontMetrics().stringWidth(label);
        g2d.drawString(label, screenX - labelWidth / 2, screenY + size / 2 + 15);
    }

    private void drawHeatingWireForExport(java.awt.Graphics2D g2d, ca.ulaval.glo2004.domain.IHeatingWireReadOnly wire,
            int margin, float scale) {
        if (wire == null)
            return;

        java.util.List<ca.ulaval.glo2004.domain.Intersection> intersections = wire.getListOfIntersections();
        if (intersections == null || intersections.size() < 2)
            return;

        float roomHeight = getFurnitureHeight();

        g2d.setStroke(new java.awt.BasicStroke(3));
        g2d.setColor(new java.awt.Color(255, 140, 0)); // Orange

        for (int i = 0; i < intersections.size() - 1; i++) {
            ca.ulaval.glo2004.domain.Intersection a = intersections.get(i);
            ca.ulaval.glo2004.domain.Intersection b = intersections.get(i + 1);

            if (a == null || b == null || a.getPosition() == null || b.getPosition() == null) {
                continue;
            }

            float ax = a.getPosition().getX();
            float ay = a.getPosition().getY();
            float bx = b.getPosition().getX();
            float by = b.getPosition().getY();

            int screenAx = margin + (int) (ax * scale);
            int screenAy = margin + (int) ((roomHeight - ay) * scale);
            int screenBx = margin + (int) (bx * scale);
            int screenBy = margin + (int) ((roomHeight - by) * scale);

            g2d.drawLine(screenAx, screenAy, screenBx, screenBy);
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated
    // Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        newRoomButton = new javax.swing.JButton();
        newProjectButton = new javax.swing.JButton();
        openProjectButton = new javax.swing.JButton();
        exportButton = new javax.swing.JButton();
        saveButton = new javax.swing.JButton();

        undoButton = new javax.swing.JButton();
        redoButton = new javax.swing.JButton();

        zoomInButton = new javax.swing.JButton();
        zoomOutButton = new javax.swing.JButton();

        trashButton = new javax.swing.JButton();

        createFruitButtonGroup = new javax.swing.ButtonGroup();
        mainPanel = new javax.swing.JPanel();
        buttonTopPanel = new javax.swing.JPanel(new FlowLayout(FlowLayout.LEFT));
        selectionButton = new javax.swing.JToggleButton();
        additionButton = new javax.swing.JToggleButton();
        itemTypeBox = new javax.swing.JComboBox();
        jSplitPane1 = new javax.swing.JSplitPane();
        mainScrollPane = new javax.swing.JScrollPane();
        jTabbedPane1 = new javax.swing.JTabbedPane();
        jPanel1 = new javax.swing.JPanel();

        createFruitButtonGroup.add(selectionButton);
        createFruitButtonGroup.add(additionButton);

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Heat my floor");

        mainPanel.setLayout(new java.awt.BorderLayout());

        buttonTopPanel.setPreferredSize(new java.awt.Dimension(400, 35));

        newRoomButton.setText("Nouvelle Pièce");
        newRoomButton.setToolTipText("");
        newRoomButton.setPreferredSize(new java.awt.Dimension(130, 23));
        newRoomButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                // TODO
            }
        });
        buttonTopPanel.add(newRoomButton);

        newProjectButton.setText("Nouveau Projet");
        newProjectButton.setToolTipText("");
        newProjectButton.setPreferredSize(new java.awt.Dimension(135, 23));
        newProjectButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                // TODO
            }
        });

        buttonTopPanel.add(newProjectButton);
        openProjectButton.setText("Ouvrir Projet");
        openProjectButton.setToolTipText("");
        openProjectButton.setPreferredSize(new java.awt.Dimension(120, 23));
        openProjectButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                // TODO
            }
        });

        buttonTopPanel.add(openProjectButton);
        exportButton.setText("Exporter");
        exportButton.setToolTipText("");
        exportButton.setPreferredSize(new java.awt.Dimension(105, 23));
        exportButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                // TODO
            }
        });
        buttonTopPanel.add(exportButton);

        saveButton.setText("Sauvegarder");
        saveButton.setToolTipText("");
        saveButton.setPreferredSize(new java.awt.Dimension(115, 23));
        saveButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                // TODO
            }
        });
        buttonTopPanel.add(saveButton);

        undoButton.setText("↶");
        undoButton.setToolTipText("");
        undoButton.setPreferredSize(new java.awt.Dimension(105, 23));
        undoButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                // TODO
            }
        });
        buttonTopPanel.add(undoButton);

        redoButton.setText("↷");
        redoButton.setToolTipText("");
        redoButton.setPreferredSize(new java.awt.Dimension(105, 23));
        redoButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                // TODO
            }
        });
        buttonTopPanel.add(redoButton);

        zoomInButton.setText("＋");
        zoomInButton.setToolTipText("");
        zoomInButton.setPreferredSize(new java.awt.Dimension(105, 23));
        zoomInButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                // TODO
            }
        });
        buttonTopPanel.add(zoomInButton);

        zoomOutButton.setText("－");
        zoomOutButton.setToolTipText("");
        zoomOutButton.setPreferredSize(new java.awt.Dimension(105, 23));
        zoomOutButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                // TODO
            }
        });

        buttonTopPanel.add(zoomOutButton);
        trashButton.setText("🗑");
        trashButton.setToolTipText("");
        trashButton.setPreferredSize(new java.awt.Dimension(105, 23));
        trashButton.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                // TODO
            }
        });
        buttonTopPanel.add(trashButton);

        // ✅ SUPPRIMÉ : Le bouton "Terminer l'édition" de la toolbar
        // Il reste uniquement dans le panneau de gauche (EditPanel)

        mainPanel.add(buttonTopPanel, java.awt.BorderLayout.NORTH);

        jSplitPane1.setMinimumSize(new java.awt.Dimension(0, 202));
        jSplitPane1.setPreferredSize(new Dimension(java.awt.Toolkit.getDefaultToolkit().getScreenSize().width,
                (int) (java.awt.Toolkit.getDefaultToolkit().getScreenSize().height * 0.5)));

        mainScrollPane.setMinimumSize(new java.awt.Dimension(0, 0));
        mainScrollPane.setPreferredSize(
                new Dimension((int) (java.awt.Toolkit.getDefaultToolkit().getScreenSize().width * 0.85),
                        (int) (java.awt.Toolkit.getDefaultToolkit().getScreenSize().height * 0.5)));

        javax.swing.JPanel furnituresPanel = new javax.swing.JPanel();
        furnituresPanel.setLayout(new java.awt.GridLayout(0, 1, 10, 10));
        javax.swing.JButton litButton = new javax.swing.JButton("Lit");
        javax.swing.JButton toiletteButton = new javax.swing.JButton("Toilette");
        javax.swing.JButton doucheButton = new javax.swing.JButton("Douche");
        javax.swing.JButton bainButton = new javax.swing.JButton("Bain");
        javax.swing.JButton placardButton = new javax.swing.JButton("Placard");
        javax.swing.JButton armoireButton = new javax.swing.JButton("Armoire");
        furnituresPanel.add(litButton);
        furnituresPanel.add(toiletteButton);
        furnituresPanel.add(doucheButton);
        furnituresPanel.add(bainButton);
        furnituresPanel.add(placardButton);
        furnituresPanel.add(armoireButton);
        mainScrollPane.setViewportView(new javax.swing.JPanel());

        jTabbedPane1.setPreferredSize(new java.awt.Dimension(0, 540));
        jPanel1.setPreferredSize(
                new Dimension((int) (java.awt.Toolkit.getDefaultToolkit().getScreenSize().width * 0.15),
                        (int) (java.awt.Toolkit.getDefaultToolkit().getScreenSize().height * 0.75)));
        jPanel1.setLayout(new java.awt.BorderLayout());
        jPanel1.add(furnituresPanel, java.awt.BorderLayout.NORTH);
        jTabbedPane1.addTab("Meubles", null, jPanel1, "");
        jSplitPane1.setLeftComponent(jTabbedPane1);

        javax.swing.JPanel emptyPanel = new javax.swing.JPanel();
        jSplitPane1.setRightComponent(emptyPanel);

        mainPanel.add(jSplitPane1, java.awt.BorderLayout.CENTER);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(mainPanel, javax.swing.GroupLayout.DEFAULT_SIZE, 1877, Short.MAX_VALUE));
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(mainPanel, javax.swing.GroupLayout.DEFAULT_SIZE, 577, Short.MAX_VALUE));

        pack();
    }// </editor-fold>//GEN-END:initComponents

    public void setMode(ApplicationMode newMode) {
        this.actualMode = newMode;
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton newRoomButton;
    private javax.swing.JButton newProjectButton;
    private javax.swing.JButton openProjectButton;
    private javax.swing.JButton exportButton;

    private javax.swing.JButton saveButton;
    private javax.swing.JButton undoButton;
    private javax.swing.JButton redoButton;

    private javax.swing.JButton zoomInButton;
    private javax.swing.JButton zoomOutButton;

    private javax.swing.JButton trashButton;

    private javax.swing.JToggleButton additionButton;
    private javax.swing.JPanel buttonTopPanel;
    private javax.swing.ButtonGroup createFruitButtonGroup;
    // private javax.swing.JMenu editMenu;
    // private javax.swing.JMenu fileMenu;
    private javax.swing.JComboBox itemTypeBox;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JSplitPane jSplitPane1;
    private javax.swing.JTabbedPane jTabbedPane1;
    private javax.swing.JPanel mainPanel;
    private javax.swing.JScrollPane mainScrollPane;
    // private javax.swing.JMenuItem openMenuItem;
    // private javax.swing.JMenuItem quitMenuItem;
    private javax.swing.JToggleButton selectionButton;
    // private javax.swing.JMenuBar topMenuBar;
    // End of variables declaration//GEN-END:variables

    public int addThermostat(int wallId, float distance) {
        return controller.addThermostat(currentRoomId, wallId, distance);
    }

    public boolean updateThermostat(int thermostatId, int wallId, float distance) {
        return controller.updateThermostat(currentRoomId, thermostatId, wallId, distance);
    }

    public boolean deleteThermostat(int thermostatId) {
        return controller.deleteThermostat(currentRoomId, thermostatId);
    }

    public List<ca.ulaval.glo2004.domain.IThermostatReadOnly> getThermostats() {
        return controller.getThermostats(currentRoomId);
    }

    public ca.ulaval.glo2004.domain.IThermostatReadOnly getThermostatInfo(int thermostatId) {
        return controller.getThermostat(currentRoomId, thermostatId);
    }

    public int selectThermostat(float worldX, float worldY) {
        float tolerance = 10.0f / drawingPanel.getScale();
        return controller.selectThermostat(currentRoomId, worldX, worldY, tolerance);
    }

    public void selectThermostatForEditing(int thermostatId) {
        exitHeatingWireEditMode();
        editionPanel.updateThermostatInfo();
    }

    public void updateThermostatNoHistory(int thermostatId, int wallId, float distance) {
        controller.updateThermostatNoHistory(currentRoomId, thermostatId, wallId, distance);
    }

    public void recordThermostatUpdate(int oldWallId, float oldDistance, int newWallId, float newDistance) {
        List<ca.ulaval.glo2004.domain.IThermostatReadOnly> thermostats = getThermostats();
        if (!thermostats.isEmpty()) {
            int thermostatId = thermostats.get(0).getId();
            controller.updateThermostatNoHistory(currentRoomId, thermostatId, oldWallId, oldDistance);
            controller.updateThermostat(currentRoomId, thermostatId, newWallId, newDistance);
            editionPanel.updateThermostatInfo();
        }
    }

    public void repaintDrawingPanel() {
        if (drawingPanel != null) {
            drawingPanel.repaint();
        }
    }

    // ========== Gestion des murs pour éléments chauffants ==========

    /**
     * @return le nombre de murs de la pièce actuelle
     */
    public int getWallCount() {
        return controller.getWallCount(currentRoomId);
    }

    /**
     * @return le nom du mur pour l'affichage
     */
    public String getWallName(int wallId) {
        return controller.getWallName(currentRoomId, wallId);
    }

    /**
     * @return la longueur d'un mur en pouces
     */
    public float getWallLength(int wallId) {
        return controller.getWallLength(currentRoomId, wallId);
    }

    /**
     * Modifie la longueur d'un mur d'une pièce irrégulière
     */
    public boolean updateWallLength(int wallId, float newLength) {
        return controller.updateWallLength(currentRoomId, wallId, newLength);
    }

    /**
     * Détecte automatiquement sur quel mur se trouve un élément chauffant
     * 
     * @param heatingElementId ID de l'élément
     * @return ID du mur (0-3) ou -1 si non détecté
     */
    public int detectHeatingElementWall(int heatingElementId) {
        return controller.detectHeatingElementWall(currentRoomId, heatingElementId);
    }

    // ========== Accès pour la vue (DrawingPanel) ==========
    public Membrane getCurrentMembrane() {
        return controller.getMembrane(currentRoomId);
    }

    public IHeatingWireReadOnly getCurrentHeatingWire() {
        return controller.getHeatingWire(currentRoomId);
    }

    // public void appendHeatingWireIntersection(int intersectionId) {
    // controller.appendHeatingWireIntersection(currentRoomId, intersectionId);
    // refreshDisplay();
    // }

    private String lastHeatingWireEditError = null;

    public String getLastHeatingWireEditError() {
        return lastHeatingWireEditError;
    }

    /**
     * Ajoute une intersection au chemin du fil chauffant.
     * Retourne true si ajouté, false sinon + message dans lastHeatingWireEditError
     */
    public void appendHeatingWireIntersection(int intersectionId) {

        // 1) Si l'intersection est déjà sur le fil : on tronque.
        boolean truncated = controller.truncateHeatingWireAt(currentRoomId, intersectionId);
        if (truncated) {
            // ✅ IMPORTANT : après tronquage, on doit regénérer la fin automatiquement
            boolean completed = controller.continueAutoHeatingWireFromLastWithRollback(currentRoomId);
            if (!completed) {
                String msg = controller.getLastHeatingWireEditError(currentRoomId);
                if (msg == null || msg.isEmpty())
                    msg = "Impossible de compléter le fil.";
                if (editionPanel != null)
                    editionPanel.showHeatingWireError(msg);
            } else {
                if (editionPanel != null)
                    editionPanel.clearHeatingWireError();
            }
            refreshDisplay();
            return;
        }

        // 2) Sinon on tente d'étendre le fil
        boolean ok = controller.appendHeatingWireIntersection(currentRoomId, intersectionId);
        if (!ok) {
            String msg = controller.getLastHeatingWireEditError(currentRoomId);
            if (msg == null || msg.isEmpty())
                msg = "Chemin invalide.";
            if (editionPanel != null)
                editionPanel.showHeatingWireError(msg);
            refreshDisplay();
            return;
        }

        boolean completed = controller.continueAutoHeatingWireFromLastWithRollback(currentRoomId);
        if (!completed) {
            String msg = controller.getLastHeatingWireEditError(currentRoomId);
            if (msg == null || msg.isEmpty())
                msg = "Impossible de compléter le fil.";
            if (editionPanel != null)
                editionPanel.showHeatingWireError(msg);
        } else {
            if (editionPanel != null)
                editionPanel.clearHeatingWireError();
        }

        refreshDisplay();
    }

    /**
     * Met à jour la direction du fil chauffant à partir d'une intersection donnée.
     * Utilise le système en 2 clics : ancre (sur le fil) + cible (direction adjacente).
     * 
     * @param anchorIntersectionId ID de l'intersection sur le fil existant
     * @param targetIntersectionId ID de l'intersection adjacente (nouvelle direction)
     * @return true si la mise à jour a réussi, false sinon
     */
    public boolean updateHeatingWireDirection(int anchorIntersectionId, int targetIntersectionId) {
        System.out.println("[DEBUG MainWindow] updateHeatingWireDirection appelé : roomId=" + currentRoomId + ", anchor=" + anchorIntersectionId + ", target=" + targetIntersectionId);
        boolean success = controller.updateHeatingWireDirection(currentRoomId, anchorIntersectionId, targetIntersectionId);
        System.out.println("[DEBUG MainWindow] Résultat du controller = " + success);
        
        if (!success) {
            String msg = controller.getLastHeatingWireEditError(currentRoomId);
            if (msg == null || msg.isEmpty()) {
                msg = "Impossible de recalculer le fil à partir de ce point.";
            }
            if (editionPanel != null) {
                editionPanel.showHeatingWireError(msg);
            }
        } else {
            if (editionPanel != null) {
                editionPanel.clearHeatingWireError();
            }
        }
        
        refreshDisplay();
        return success;
    }

    /**
     * Si l’utilisateur clique un point déjà sur le fil : on tronque.
     */
    // public boolean truncateHeatingWireAt(int intersectionId) {
    // setHeatingWireEditError(null);

    // if (heatingWire == null || heatingWire.getListOfIntersections() == null) {
    // setHeatingWireEditError("Aucun fil à éditer.");
    // return false;
    // }

    // List<Intersection> path = heatingWire.getListOfIntersections();
    // int idx = -1;
    // for (int i = 0; i < path.size(); i++) {
    // Intersection it = path.get(i);
    // if (it != null && it.getId() == intersectionId) {
    // idx = i;
    // break;
    // }
    // }

    // if (idx < 0) return false;

    // while (path.size() > idx + 1) {
    // path.remove(path.size() - 1);
    // }
    // return true;
    // }

    public boolean isWirePointOnObstacle(float x, float y) {
        Position pos = new Position(x, y);
        return controller.isPointOnObstacle(currentRoomId, pos);
    }

    // Réinitialiser le fil chauffant de la pièce courante
    public void resetHeatingWire() {
        controller.resetHeatingWire(currentRoomId);
        refreshDisplay();
    }

    // Quitter le mode édition du fil chauffant
    public void exitHeatingWireEditMode() {
        drawingPanel.setHeatingWireEditMode(false);
        drawingPanel.setManualEditMode(false);
        controller.setManualWireEditMode(currentRoomId, false);  // Réactive la régénération auto
        refreshDisplay();
    }

    public boolean hasThermostatInCurrentRoom() {
        if (currentRoomId < 0) {
            return false;
        }

        return !controller.getThermostats(currentRoomId).isEmpty();
    }

    /**
     * Déplace une pièce irrégulière (translation de tous les éléments)
     */
    public void translateIrregularRoom(float deltaX, float deltaY) {
        if (controller == null)
            return;
        controller.translateIrregularRoom(currentRoomId, deltaX, deltaY);
        refreshDisplay();
    }

    /**
     * Normalise la position de la pièce irrégulière (remet le coin en bas à gauche
     * à 0,0)
     */
    public void normalizeIrregularRoomPosition() {
        if (controller == null)
            return;
        controller.normalizeIrregularRoomPosition(currentRoomId);
        refreshDisplay();
    }

    private static final class LoadingDialog extends JDialog {
        LoadingDialog(Window parent, String message) {
            super(parent, "Génération en cours", ModalityType.APPLICATION_MODAL);
            setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
            setResizable(false);

            JProgressBar bar = new JProgressBar();
            bar.setIndeterminate(true);

            JLabel label = new JLabel(message);

            JPanel panel = new JPanel(new BorderLayout(10, 10));
            panel.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
            panel.add(label, BorderLayout.NORTH);
            panel.add(bar, BorderLayout.CENTER);

            setContentPane(panel);
            pack();
            setLocationRelativeTo(parent);
        }
    }

    public boolean applyManualWireDragEdit(int anchorIntersectionId, int targetIntersectionId) {
        // Cette méthode doit garantir : soit on applique le NOUVEAU fil complet, soit
        // on garde l'ancien.

        // 1) Tentative atomique côté domaine (Room)
        boolean ok = controller.regenerateHeatingWireFromDrag(currentRoomId, anchorIntersectionId,
                targetIntersectionId);

        if (!ok) {
            String msg = controller.getLastHeatingWireEditError(currentRoomId);
            if (editionPanel != null) {
                editionPanel.showHeatingWireError(msg != null ? msg : "Chemin invalide.");
            }
            refreshDisplay();
            return false;
        }

        if (editionPanel != null)
            editionPanel.clearHeatingWireError();
        refreshDisplay();
        return true;
    }

    public boolean applyManualTurn(int anchorIntersectionId, Room.Direction dir) {
        boolean ok = controller.regenerateHeatingWireFromTurn(currentRoomId, anchorIntersectionId, dir);
        if (!ok) {
            String msg = controller.getLastHeatingWireEditError(currentRoomId);
            if (editionPanel != null)
                editionPanel.showHeatingWireError(msg != null ? msg : "Chemin invalide.");
            refreshDisplay();
            return false;
        }
        if (editionPanel != null)
            editionPanel.clearHeatingWireError();
        refreshDisplay();
        return true;
    }

    public boolean applyManualWireTurnEdit(Integer anchorIntersectionId, Room.Direction dir) {
        boolean ok = controller.regenerateHeatingWireFromTurn(currentRoomId, anchorIntersectionId, dir);

        if (!ok) {
            String msg = controller.getLastHeatingWireEditError(currentRoomId);
            if (editionPanel != null) {
                editionPanel.showHeatingWireError(msg != null ? msg : "Chemin invalide.");
            }
            refreshDisplay();
            return false;
        }

        if (editionPanel != null)
            editionPanel.clearHeatingWireError();
        refreshDisplay();
        return true;
    }

}