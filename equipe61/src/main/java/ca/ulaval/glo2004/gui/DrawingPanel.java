package ca.ulaval.glo2004.gui;

import ca.ulaval.glo2004.domain.IFurnitureReadOnly;
import ca.ulaval.glo2004.domain.IHeatingElementReadOnly;
import ca.ulaval.glo2004.utils.Position;
import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.domain.Membrane;
import ca.ulaval.glo2004.domain.Room;
import ca.ulaval.glo2004.domain.IHeatingWireReadOnly;
import ca.ulaval.glo2004.domain.Intersection;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

public class DrawingPanel extends JPanel {

    private MainWindow mainWindow;
    private Point dragStartPoint;
    private int selectedFurnitureId = -1;
    private boolean isDraggingView = false;

    private Position initialFurniturePosition = null;
    private Dimension initialFurnitureDimension = null;

    private int selectedHeatingElementId = -1;
    private boolean isHeatingElementSelected = false;

    private Position initialHeatingElementPosition = null;
    private Dimension initialHeatingElementDimension = null;

    private int selectedPolygonPointIndex = -1;
    private Position initialPolygonPointPosition = null;
    private boolean isDraggingPolygonPoint = false;

    private float scale = 2.0f;
    private Point offset = new Point(50, 50);

    private int selectedDrainFurnitureId = -1;
    private boolean isDrainSelected = false;

    private Float initialDrainLocalX = null;
    private Float initialDrainLocalY = null;

    private int selectedThermostatId = -1;
    private boolean isThermostatSelected = false;
    private Integer initialThermostatWallId = null;
    private Float initialThermostatDistance = null;

    private boolean isDraggingHeatingElement = false;
    private boolean isValidHeatingElementPosition = true;
    private float previewHeatingX = 0;
    private float previewHeatingY = 0;
    private float previewHeatingRotation = 0;
    private float initialHeatingRotation = 0;

    private boolean heatingWireEditMode = false;
    private Intersection hoveredIntersection = null;
    private boolean isDrawingHeatingWire = false;

    private boolean isResizingIrregularRoom = false;
    private int resizeCornerIndex = -1; // Index du coin utilisé pour le redimensionnement
    private Point initialResizeMousePoint = null;
    private List<Position> initialPolygonPointsForResize = null;

    private boolean manualWaitingSecondClick = false;
    private Integer manualAnchorIntersectionId = null;

    public DrawingPanel(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        setBackground(Color.WHITE);
        setPreferredSize(new java.awt.Dimension(800, 600));
        setFocusable(true); // Pour recevoir les événements clavier

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                // Clic droit pour annuler la sélection en mode manuel
                if (SwingUtilities.isRightMouseButton(e) && manualEditMode && manualWaitingSecondClick) {
                    manualWaitingSecondClick = false;
                    manualAnchorIntersectionId = null;
                    repaint();
                    return;
                }
                handleMousePressed(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                handleMouseReleased(e);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                handleMouseClicked(e);
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                handleMouseDragged(e);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                handleMouseMoved(e);
            }
        });

        addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                handleMouseWheel(e);
            }
        });
    }

    private void handleMousePressed(MouseEvent e) {
        dragStartPoint = e.getPoint();

        float worldX = (e.getX() - offset.x) / scale;
        float worldY = mainWindow.getCoordinateReferenceHeight()
                - (e.getY() - offset.y) / scale;

        // ============================================================
        // MODE MANUEL — LOGIQUE EN DEUX CLICS
        // ============================================================
        if (manualEditMode && SwingUtilities.isLeftMouseButton(e)) {

            // ─────────────────────────────────────────────
            // 1er clic : sélection de l’ANCRE (sur le fil)
            // ─────────────────────────────────────────────
            if (!manualWaitingSecondClick) {
                int anchorId = findClosestHeatingWireIntersectionId(worldX, worldY);
                if (anchorId != -1) {
                    manualAnchorIntersectionId = anchorId;
                    manualWaitingSecondClick = true;
                    repaint(); // feedback visuel (optionnel)
                    return;
                }
                // clic ailleurs → on ignore
                return;
            }

            // ─────────────────────────────────────────────
            // 2e clic : sélection de la DIRECTION (voisin)
            // ─────────────────────────────────────────────
            int targetId = findClosestMembraneIntersectionId(e.getX(), e.getY());
            if (targetId == -1) {
                repaint();
                return;
            }

            // Vérif adjacency STRICTE : le 2e clic doit être un voisin direct
            Intersection anchor = findIntersectionByIdInMembrane(manualAnchorIntersectionId);
            Intersection target = findIntersectionByIdInMembrane(targetId);
            System.out.println("[DEBUG MODE MANUEL] Anchor=" + (anchor != null ? anchor.getId() : "null") + ", Target=" + (target != null ? target.getId() : "null"));
            
            boolean adjacent = (anchor != null && target != null) ? isAdjacentGrid(anchor, target) : false;
            System.out.println("[DEBUG MODE MANUEL] Adjacent = " + adjacent);

            if (anchor == null || target == null || !adjacent) {
                // Message d'erreur si pas adjacent
                JOptionPane.showMessageDialog(this,
                    "L'intersection cible doit être adjacente à l'ancre (haut/bas/gauche/droite).",
                    "Direction invalide",
                    JOptionPane.WARNING_MESSAGE);
                
                // Reset l'état pour recommencer
                manualWaitingSecondClick = false;
                manualAnchorIntersectionId = null;
                repaint();
                return;
            }

            // Appel au Controller pour mettre à jour le fil avec la commande
            System.out.println("[DEBUG MODE MANUEL] Appel updateHeatingWireDirection(" + manualAnchorIntersectionId + ", " + targetId + ")");
            boolean success = mainWindow.updateHeatingWireDirection(
                manualAnchorIntersectionId, 
                targetId
            );
            System.out.println("[DEBUG MODE MANUEL] Résultat = " + success);

            if (!success) {
                JOptionPane.showMessageDialog(this,
                    "Impossible de recalculer le fil à partir de ce point.",
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE);
            }

            // Reset état pour le prochain clic (mais reste en mode manuel)
            manualWaitingSecondClick = false;
            manualAnchorIntersectionId = null;
            // NOTE: On ne désactive PAS manualEditMode pour permettre d'autres modifications

            repaint();
            return;

        }

        // ============================================================
        // MODE ÉDITION NORMAL (ancien système - 1 seul clic)
        // NE PAS UTILISER SI ON EST EN MODE MANUEL
        // ============================================================

        if (heatingWireEditMode && !manualEditMode && SwingUtilities.isLeftMouseButton(e)) {
            isDrawingHeatingWire = true;
            handleHeatingWireClick(worldX, worldY);
            repaint();
            return;
        }

        if (mainWindow.isInIrregularRoomEditMode()) {
            selectedPolygonPointIndex = mainWindow.selectPolygonPoint(worldX, worldY);
            if (selectedPolygonPointIndex != -1) {
                isDraggingPolygonPoint = true;
                List<Position> points = mainWindow.getRoomPolygonPoints();
                if (selectedPolygonPointIndex < points.size()) {
                    Position p = points.get(selectedPolygonPointIndex);
                    initialPolygonPointPosition = new Position(p.getX(), p.getY());
                }
                selectedFurnitureId = -1;
                selectedHeatingElementId = -1;
                isHeatingElementSelected = false;
                isDraggingView = false;
                return;
            }
        }

        // Vérifier si on veut redimensionner la pièce irrégulière
        if (mainWindow.isRoomIrregular() && !mainWindow.isInIrregularRoomEditMode()) {
            resizeCornerIndex = detectResizeCorner(worldX, worldY);
            if (resizeCornerIndex != -1) {
                isResizingIrregularRoom = true;
                initialResizeMousePoint = e.getPoint();

                // Sauvegarder l'état initial du polygone
                initialPolygonPointsForResize = new ArrayList<>();
                for (Position p : mainWindow.getRoomPolygonPoints()) {
                    initialPolygonPointsForResize.add(new Position(p.getX(), p.getY()));
                }

                selectedFurnitureId = -1;
                selectedHeatingElementId = -1;
                isHeatingElementSelected = false;
                isDraggingView = false;
                System.out.println("=== DÉBUT REDIMENSIONNEMENT COIN " + resizeCornerIndex + " ===");
                return;
            }
        }

        isDrainSelected = false;
        selectedDrainFurnitureId = -1;
        isThermostatSelected = false;
        selectedThermostatId = -1;

        // Vérifier si on clique sur un thermostat
        selectedThermostatId = mainWindow.selectThermostat(worldX, worldY);
        if (selectedThermostatId != -1) {
            isThermostatSelected = true;
            mainWindow.selectThermostatForEditing(selectedThermostatId);

            // Sauvegarder la position initiale du thermostat
            ca.ulaval.glo2004.domain.IThermostatReadOnly thermostat = mainWindow
                    .getThermostatInfo(selectedThermostatId);
            if (thermostat != null) {
                initialThermostatWallId = thermostat.getWallId();
                initialThermostatDistance = thermostat.getDistanceOnWall();
                System.out.println("=== THERMOSTAT SÉLECTIONNÉ ===");
                System.out.println("ID: " + selectedThermostatId);
                System.out.println("WallId initial: " + initialThermostatWallId);
                System.out.println("Distance initiale: " + initialThermostatDistance);
                System.out.println(
                        "Position: " + thermostat.getPosition().getX() + ", " + thermostat.getPosition().getY());
            }

            isDraggingView = false;
            isHeatingElementSelected = false;
            selectedFurnitureId = -1;
            selectedHeatingElementId = -1;
            return;
        }

        int drainFurnitureId = findDrainAtWorldPosition(worldX, worldY);
        if (drainFurnitureId != -1) {
            isDrainSelected = true;
            selectedDrainFurnitureId = drainFurnitureId;
            mainWindow.selectDrainForFurniture(drainFurnitureId);

            // Sauvegarder la position initiale du drain
            IFurnitureReadOnly furniture = mainWindow.getFurnitureInfo(drainFurnitureId);
            if (furniture != null && furniture.hasDrain()) {
                initialDrainLocalX = furniture.getDrainLocalX();
                initialDrainLocalY = furniture.getDrainLocalY();
            }

            isDraggingView = false;
            isHeatingElementSelected = false;
            selectedFurnitureId = drainFurnitureId;
            return;
        }

        mainWindow.selectHeatingElement(worldX, worldY);
        selectedHeatingElementId = mainWindow.getSelectedHeatingElementId();

        if (selectedHeatingElementId != -1) {
            isHeatingElementSelected = true;
            selectedFurnitureId = -1;
            isDraggingView = false;
            isDraggingPolygonPoint = false;

            IHeatingElementReadOnly element = mainWindow.getHeatingElementInfo(selectedHeatingElementId);
            if (element != null) {
                Position pos = element.getPosition();
                Dimension dim = element.getDimension();
                initialHeatingElementPosition = new Position(pos.getX(), pos.getY());
                initialHeatingElementDimension = new Dimension(dim.getLenght(), dim.getWidth());

                // Initialiser les variables de preview pour le drag
                isDraggingHeatingElement = false;
                isValidHeatingElementPosition = true;
                previewHeatingX = pos.getX();
                previewHeatingY = pos.getY();
                previewHeatingRotation = element.getRotation();
                initialHeatingRotation = element.getRotation();
            }
            initialFurniturePosition = null;
        } else {
            mainWindow.selectFurniture(worldX, worldY);
            selectedFurnitureId = mainWindow.getSelectedFurnitureId();

            if (selectedFurnitureId == -1) {
                isDraggingView = true;
                isHeatingElementSelected = false;
                isDraggingPolygonPoint = false;
                initialFurniturePosition = null;
                initialFurnitureDimension = null;
                initialHeatingElementPosition = null;
                initialHeatingElementDimension = null;
            } else {
                isHeatingElementSelected = false;
                isDraggingView = false;
                isDraggingPolygonPoint = false;
                IFurnitureReadOnly furniture = mainWindow.getFurnitureInfo(selectedFurnitureId);
                if (furniture != null) {
                    Position pos = furniture.getPosition();
                    Dimension dim = furniture.getDimension();
                    initialFurniturePosition = new Position(pos.getX(), pos.getY());
                    initialFurnitureDimension = new Dimension(dim.getLenght(), dim.getWidth());
                }
                initialHeatingElementPosition = null;
                initialHeatingElementDimension = null;
            }
        }
    }

    private void handleMouseReleased(MouseEvent e) {

        // ====== MODE MANUEL (DRAG FIL) : décaler/forcer une direction + régénérer la
        // suite (atomique) ======
        // Règle: on ne laisse jamais un demi-fil. Soit l'opération réussit => nouveau
        // fil complet,
        // soit elle échoue => rollback côté domaine (MainWindow/controller) et on garde
        // l'ancien.
        if (manualEditMode && draggedAnchorIntersectionId != null) {

            final Integer anchorId = draggedAnchorIntersectionId;

            // On calcule la direction à partir du drag (pas besoin de targetId exact)
            final Point dropScreen = e.getPoint();
            final Point anchorScreen = dragStartPoint != null ? dragStartPoint : dropScreen;

            int dx = dropScreen.x - anchorScreen.x;
            int dy = dropScreen.y - anchorScreen.y;

            // Reset état drag (UI) AVANT d'appliquer la transaction
            draggedAnchorIntersectionId = null;
            hoveredTargetIntersectionId = null;

            // Si l'utilisateur n'a pas vraiment "drag", on ne fait rien
            if (Math.abs(dx) < 3 && Math.abs(dy) < 3) {
                repaint();
                return;
            }

            // Déterminer la direction forcée (en coordonnées écran : y+ = vers le bas)
            Room.Direction dir;
            if (Math.abs(dx) >= Math.abs(dy)) {
                dir = (dx >= 0) ? Room.Direction.RIGHT : Room.Direction.LEFT;
            } else {
                dir = (dy >= 0) ? Room.Direction.DOWN : Room.Direction.UP;
            }

            // Applique la modification en mode "transaction" (tout ou rien)
            // -> MainWindow doit appeler controller.regenerateHeatingWireFromTurn(...)
            boolean ok = mainWindow.applyManualWireTurnEdit(anchorId, dir);

            // En cas d'échec, MainWindow garde l'ancien fil (rollback) et affiche l'erreur.
            repaint();
            return;
        }

        // ====== TON CODE EXISTANT (inchangé) ======
        if (heatingWireEditMode && SwingUtilities.isLeftMouseButton(e)) {
            isDrawingHeatingWire = false;
            return;
        }

        if (isResizingIrregularRoom) {
            // Terminer le redimensionnement
            System.out.println("=== FIN REDIMENSIONNEMENT ===");
            isResizingIrregularRoom = false;
            resizeCornerIndex = -1;
            initialResizeMousePoint = null;
            initialPolygonPointsForResize = null;
            repaint();
            return;
        }

        if (isDraggingPolygonPoint && selectedPolygonPointIndex != -1 && initialPolygonPointPosition != null) {
            List<Position> points = mainWindow.getRoomPolygonPoints();
            if (selectedPolygonPointIndex < points.size()) {
                Position currentPos = points.get(selectedPolygonPointIndex);
                if (currentPos.getX() != initialPolygonPointPosition.getX() ||
                        currentPos.getY() != initialPolygonPointPosition.getY()) {
                    mainWindow.recordPolygonPointUpdate(selectedPolygonPointIndex,
                            initialPolygonPointPosition.getX(), initialPolygonPointPosition.getY(),
                            currentPos.getX(), currentPos.getY());
                }
            }
            isDraggingPolygonPoint = false;
            selectedPolygonPointIndex = -1;
            initialPolygonPointPosition = null;

        } else if (isDraggingHeatingElement && isHeatingElementSelected && selectedHeatingElementId != -1) {
            // Valider la position finale de l'élément chauffant
            isDraggingHeatingElement = false;

            if (!isValidHeatingElementPosition) {
                // Position invalide - remettre à la position ET rotation d'origine
                mainWindow.showHeatingElementError("Impossible: élément chauffant sort de la pièce");

                if (initialHeatingElementPosition != null && initialHeatingElementDimension != null) {
                    mainWindow.editHeatingElementWithRotationNoHistory(
                            initialHeatingElementDimension.getWidth(),
                            initialHeatingElementDimension.getLenght(),
                            initialHeatingElementPosition.getX(),
                            initialHeatingElementPosition.getY(),
                            initialHeatingRotation // Utiliser la rotation INITIALE sauvegardée
                    );
                }
            } else {
                // Position valide, enregistrer le changement dans l'historique
                mainWindow.clearHeatingElementError();

                if (initialHeatingElementPosition != null && initialHeatingElementDimension != null) {
                    IHeatingElementReadOnly element = mainWindow.getHeatingElementInfo(selectedHeatingElementId);
                    if (element != null) {
                        Position currentPos = element.getPosition();
                        Dimension currentDim = element.getDimension();

                        if (currentPos.getX() != initialHeatingElementPosition.getX() ||
                                currentPos.getY() != initialHeatingElementPosition.getY()) {
                            mainWindow.recordHeatingElementUpdate(
                                    initialHeatingElementDimension.getWidth(),
                                    initialHeatingElementDimension.getLenght(),
                                    initialHeatingElementPosition.getX(),
                                    initialHeatingElementPosition.getY(),
                                    currentDim.getWidth(),
                                    currentDim.getLenght(),
                                    currentPos.getX(),
                                    currentPos.getY());
                        }
                    }
                }
            }

            repaint();
            mainWindow.refreshDisplay(); // Mettre à jour le sélecteur de mur

        } else if (isThermostatSelected && selectedThermostatId != -1 && initialThermostatWallId != null
                && initialThermostatDistance != null) {
            // Enregistrer le déplacement du thermostat dans l'historique
            ca.ulaval.glo2004.domain.IThermostatReadOnly thermostat = mainWindow
                    .getThermostatInfo(selectedThermostatId);
            if (thermostat != null) {
                int currentWallId = thermostat.getWallId();
                float currentDistance = thermostat.getDistanceOnWall();

                if (currentWallId != initialThermostatWallId || currentDistance != initialThermostatDistance) {
                    mainWindow.recordThermostatUpdate(
                            initialThermostatWallId,
                            initialThermostatDistance,
                            currentWallId,
                            currentDistance);
                }
            }
        } else if (selectedFurnitureId != -1 && initialFurniturePosition != null && initialFurnitureDimension != null) {
            IFurnitureReadOnly furniture = mainWindow.getFurnitureInfo(selectedFurnitureId);
            if (furniture != null) {
                Position currentPos = furniture.getPosition();
                Dimension currentDim = furniture.getDimension();
                if (currentPos.getX() != initialFurniturePosition.getX() ||
                        currentPos.getY() != initialFurniturePosition.getY()) {
                    mainWindow.recordFurnitureUpdate(
                            initialFurnitureDimension.getWidth(),
                            initialFurnitureDimension.getLenght(),
                            initialFurniturePosition.getX(),
                            initialFurniturePosition.getY(),
                            currentDim.getWidth(),
                            currentDim.getLenght(),
                            currentPos.getX(),
                            currentPos.getY());
                }
            }
        }

        dragStartPoint = null;
        isDraggingView = false;
        isDrainSelected = false;
        isDraggingHeatingElement = false;
        isValidHeatingElementPosition = true;
        isThermostatSelected = false;
        selectedThermostatId = -1;
        initialFurniturePosition = null;
        initialFurnitureDimension = null;
        initialHeatingElementPosition = null;
        initialHeatingElementDimension = null;
        initialDrainLocalX = null;
        initialDrainLocalY = null;
        initialThermostatWallId = null;
        initialThermostatDistance = null;
    }

    private int findDrainAtWorldPosition(float worldX, float worldY) {
        List<IFurnitureReadOnly> furnitures = mainWindow.listFurniture();

        for (IFurnitureReadOnly f : furnitures) {
            if (!f.getIsDrain())
                continue;

            Float localX = f.getDrainLocalX();
            Float localY = f.getDrainLocalY();
            if (localX == null || localY == null)
                continue;

            // Utiliser le diamètre réel du drain pour la détection
            Float diameter = f.getDrainDiameter();
            float hitRadius = (diameter != null ? diameter : 2.0f) / 2.0f;

            float drainWorldX = f.getPosition().getX() + localX;
            float drainWorldY = f.getPosition().getY() + localY;

            float dx = worldX - drainWorldX;
            float dy = worldY - drainWorldY;

            if (dx * dx + dy * dy <= hitRadius * hitRadius) {
                return f.getId();
            }
        }
        return -1;
    }

    /**
     * Détecte si on clique sur un coin de la boîte englobante de la pièce
     * irrégulière
     * 
     * @return l'index du coin (0-3) ou -1 si aucun coin n'est proche
     */
    private int detectResizeCorner(float worldX, float worldY) {
        if (!mainWindow.isRoomIrregular()) {
            return -1;
        }

        float[] bounds = mainWindow.getRoomPolygonBounds();
        if (bounds == null) {
            return -1;
        }

        float minX = bounds[0];
        float minY = bounds[1];
        float maxX = bounds[2];
        float maxY = bounds[3];

        float threshold = 10.0f / scale; // Zone de détection des coins (en pixels monde)

        // Vérifier chaque coin de la boîte englobante
        // Coin 0: en haut à gauche (minX, maxY)
        if (Math.abs(worldX - minX) < threshold && Math.abs(worldY - maxY) < threshold) {
            return 0;
        }
        // Coin 1: en haut à droite (maxX, maxY)
        if (Math.abs(worldX - maxX) < threshold && Math.abs(worldY - maxY) < threshold) {
            return 1;
        }
        // Coin 2: en bas à gauche (minX, minY)
        if (Math.abs(worldX - minX) < threshold && Math.abs(worldY - minY) < threshold) {
            return 2;
        }
        // Coin 3: en bas à droite (maxX, minY)
        if (Math.abs(worldX - maxX) < threshold && Math.abs(worldY - minY) < threshold) {
            return 3;
        }

        return -1;
    }

    /**
     * Détecte si on clique sur le contour de la boîte englobante (pour déplacer)
     * mais PAS sur les coins (pour ne pas confondre avec le redimensionnement)
     */
    private boolean isClickOnBoundingBox(float worldX, float worldY) {
        if (!mainWindow.isRoomIrregular()) {
            return false;
        }

        float[] bounds = mainWindow.getRoomPolygonBounds();
        if (bounds == null) {
            return false;
        }

        float minX = bounds[0];
        float minY = bounds[1];
        float maxX = bounds[2];
        float maxY = bounds[3];

        float threshold = 10.0f / scale; // Zone de détection
        float cornerThreshold = 15.0f / scale; // Zone plus grande pour éviter les coins

        // Vérifier qu'on n'est PAS sur un coin
        if (Math.abs(worldX - minX) < cornerThreshold && Math.abs(worldY - maxY) < cornerThreshold)
            return false; // Coin haut gauche
        if (Math.abs(worldX - maxX) < cornerThreshold && Math.abs(worldY - maxY) < cornerThreshold)
            return false; // Coin haut droit
        if (Math.abs(worldX - minX) < cornerThreshold && Math.abs(worldY - minY) < cornerThreshold)
            return false; // Coin bas gauche
        if (Math.abs(worldX - maxX) < cornerThreshold && Math.abs(worldY - minY) < cornerThreshold)
            return false; // Coin bas droit

        // Vérifier si on est proche d'un des bords de la boîte
        boolean onLeftEdge = Math.abs(worldX - minX) < threshold && worldY >= minY && worldY <= maxY;
        boolean onRightEdge = Math.abs(worldX - maxX) < threshold && worldY >= minY && worldY <= maxY;
        boolean onTopEdge = Math.abs(worldY - maxY) < threshold && worldX >= minX && worldX <= maxX;
        boolean onBottomEdge = Math.abs(worldY - minY) < threshold && worldX >= minX && worldX <= maxX;

        return onLeftEdge || onRightEdge || onTopEdge || onBottomEdge;
    }

    private void handleMouseClicked(MouseEvent e) {
        if (e.getClickCount() == 1) {
            float worldX = (e.getX() - offset.x) / scale;
            float worldY = mainWindow.getCoordinateReferenceHeight() - (e.getY() - offset.y) / scale;

            // Ne pas utiliser l'ancien système si on est en mode manuel
            if (heatingWireEditMode && !manualEditMode) {
                handleHeatingWireClick(worldX, worldY);
                repaint();
                return;
            }

            // ===== MODE NORMAL =====
            // ✅ Vérifier les DEUX modes pour vraiment terminer l'édition
            if (mainWindow.isInIrregularRoomCreationMode() && mainWindow.isInIrregularRoomEditMode()) {
                mainWindow.addPolygonPoint(worldX, worldY);
                repaint();
                return;
            }

            mainWindow.selectHeatingElement(worldX, worldY);
            if (mainWindow.getSelectedHeatingElementId() == -1) {
                mainWindow.selectFurniture(worldX, worldY);
            }
            repaint();
        }
    }

    private void handleMouseDragged(MouseEvent e) {
        // float worldX = (e.getX() - offset.x) / scale;
        // float worldY = mainWindow.getCoordinateReferenceHeight() - (e.getY() -
        // offset.y) / scale;

        // ====== MODE MANUEL (DRAG FIL) : on choisit une cible sur la membrane ======
        if (manualEditMode && draggedAnchorIntersectionId != null) {
            int targetId = findClosestMembraneIntersectionId(e.getX(), e.getY()); // ✅ écran -> int
            hoveredTargetIntersectionId = (targetId == -1) ? null : targetId;
            repaint();
            return;
        }

        if (dragStartPoint == null)
            return;

        int dx = e.getX() - dragStartPoint.x;
        int dy = e.getY() - dragStartPoint.y;

        if (isResizingIrregularRoom && resizeCornerIndex != -1 && initialResizeMousePoint != null) {
            // Redimensionner la pièce irrégulière
            float worldStartX = (initialResizeMousePoint.x - offset.x) / scale;
            float worldStartY = mainWindow.getCoordinateReferenceHeight()
                    - (initialResizeMousePoint.y - offset.y) / scale;

            float worldEndX = (e.getX() - offset.x) / scale;
            float worldEndY = mainWindow.getCoordinateReferenceHeight() - (e.getY() - offset.y) / scale;

            // Calculer le facteur d'échelle basé sur le déplacement
            mainWindow.resizeIrregularRoomFromDrag(worldStartX, worldStartY, worldEndX, worldEndY, resizeCornerIndex);

            // Mettre à jour le point de départ pour le prochain déplacement
            initialResizeMousePoint = e.getPoint();

            repaint();
            return;
        }

        if (isDraggingPolygonPoint && selectedPolygonPointIndex != -1) {
            float worldDx = dx / scale;
            float worldDy = -dy / scale; // INVERSÉ: écran Y vers le bas = monde Y vers le haut

            List<Position> points = mainWindow.getRoomPolygonPoints();
            if (selectedPolygonPointIndex < points.size()) {
                Position currentPos = points.get(selectedPolygonPointIndex);
                float newX = currentPos.getX() + worldDx;
                float newY = currentPos.getY() + worldDy;

                // Vérifier si le déplacement est autorisé (ne bloque pas les éléments
                // chauffants)
                if (mainWindow.canMovePolygonPoint(selectedPolygonPointIndex, newX, newY)) {
                    mainWindow.updatePolygonPointNoHistory(selectedPolygonPointIndex, newX, newY);
                } else {
                    // Le déplacement est bloqué, ne rien faire
                    // Optionnel: afficher un feedback visuel
                }
            }

            dragStartPoint = e.getPoint();
            repaint();

        } else if (isDrainSelected && selectedDrainFurnitureId != -1) {
            // === déplacement du drain dans le meuble ===
            float worldDx = dx / scale;
            float worldDy = -dy / scale;

            IFurnitureReadOnly furniture = mainWindow.getFurnitureInfo(selectedDrainFurnitureId);
            if (furniture != null && furniture.getIsDrain()) {
                Float localX = furniture.getDrainLocalX();
                Float localY = furniture.getDrainLocalY();
                if (localX != null && localY != null) {
                    float currentWorldX = furniture.getPosition().getX() + localX;
                    float currentWorldY = furniture.getPosition().getY() + localY;

                    float newWorldX = currentWorldX + worldDx;
                    float newWorldY = currentWorldY + worldDy;

                    mainWindow.moveDrainInsideFurnitureNoHistory(selectedDrainFurnitureId, newWorldX, newWorldY);
                }
            }

            dragStartPoint = e.getPoint();
            repaint();

        } else if (isThermostatSelected && selectedThermostatId != -1) {
            // === déplacement du thermostat le long du mur ===
            // Position de la souris dans le monde (même système que les éléments
            // chauffants)
            float mouseWorldX = (e.getX() - offset.x) / scale;
            float mouseWorldY = mainWindow.getCoordinateReferenceHeight() - (e.getY() - offset.y) / scale;

            // System.out.println("\n=== DRAG THERMOSTAT ===");
            // System.out.println("Souris écran: (" + e.getX() + ", " + e.getY() + ")");
            // System.out.println("Souris monde: (" + mouseWorldX + ", " + mouseWorldY +
            // ")");
            // System.out.println("Pièce irrégulière: " + mainWindow.isRoomIrregular());

            if (mainWindow.isRoomIrregular()) {
                // === PIÈCE IRRÉGULIÈRE : utiliser le système de murs du polygone ===
                // System.out.println("=== DRAG THERMOSTAT (PIÈCE IRRÉGULIÈRE) ===");

                // Trouver le mur du polygone le plus proche
                ca.ulaval.glo2004.domain.Room.ThermostatWallInfo wallInfo = mainWindow
                        .findClosestWallForThermostat(mouseWorldX, mouseWorldY);

                if (wallInfo != null) {
                    int newWallId = wallInfo.wallId;
                    float newDistance = wallInfo.distanceOnWall;

                    // System.out.println("Mur polygone sélectionné: " + newWallId);
                    // System.out.println("Distance le long du mur: " + newDistance);

                    // Mettre à jour le thermostat
                    mainWindow.updateThermostatNoHistory(
                            selectedThermostatId,
                            newWallId,
                            newDistance);
                }

            } else {
                // === PIÈCE RECTANGULAIRE : utiliser le système standard ===
                float roomWidth = mainWindow.getFurnitureWidth();
                float roomHeight = mainWindow.getFurnitureHeight();

                // System.out.println("Dimensions pièce: " + roomWidth + " x " + roomHeight);

                // Déterminer le mur le plus proche
                float distLeft = mouseWorldX;
                float distRight = roomWidth - mouseWorldX;
                float distBottom = mouseWorldY; // Y=0 est en BAS
                float distTop = roomHeight - mouseWorldY; // Y=roomHeight est en HAUT

                // System.out.println("Distances - Left:" + distLeft + " Right:" + distRight + "
                // Bottom:" + distBottom + " Top:" + distTop);

                int newWallId;
                float newDistance;

                float minDist = Math.min(Math.min(distLeft, distRight), Math.min(distTop, distBottom));
                System.out.println("Distance minimale: " + minDist);

                if (minDist == distBottom) {
                    newWallId = 0; // bottom (Y proche de 0)
                    newDistance = Math.max(0, Math.min(mouseWorldX, roomWidth));
                    System.out.println("→ Mur BOTTOM (0), distance=" + newDistance);
                } else if (minDist == distRight) {
                    newWallId = 1; // right
                    newDistance = Math.max(0, Math.min(mouseWorldY, roomHeight));
                    System.out.println("→ Mur RIGHT (1), distance=" + newDistance);
                } else if (minDist == distTop) {
                    newWallId = 2; // top (Y proche de roomHeight)
                    newDistance = Math.max(0, Math.min(mouseWorldX, roomWidth));
                    System.out.println("→ Mur TOP (2), distance=" + newDistance);
                } else {
                    newWallId = 3; // left
                    newDistance = Math.max(0, Math.min(mouseWorldY, roomHeight));
                    System.out.println("→ Mur LEFT (3), distance=" + newDistance);
                }

                mainWindow.updateThermostatNoHistory(selectedThermostatId, newWallId, newDistance);
            }

            dragStartPoint = e.getPoint();
            repaint();

        } else if (isHeatingElementSelected && selectedHeatingElementId != -1) {
            // === déplacement des éléments chauffants ===
            isDraggingHeatingElement = true;
            float worldDx = dx / scale;
            float worldDy = -dy / scale;

            IHeatingElementReadOnly element = mainWindow.getHeatingElementInfo(selectedHeatingElementId);
            if (element != null) {
                Position pos = element.getPosition();
                Dimension dim = element.getDimension();

                // Position de la souris dans le monde
                float mouseWorldX = (e.getX() - offset.x) / scale;
                float mouseWorldY = mainWindow.getCoordinateReferenceHeight() - (e.getY() - offset.y) / scale;

                // Vérifier si la pièce est irrégulière
                if (mainWindow.isRoomIrregular()) {
                    // Trouver le mur le plus proche de la souris
                    ca.ulaval.glo2004.domain.Room.WallSegment closestWall = mainWindow.findClosestWallForHeatingElement(
                            mouseWorldX, mouseWorldY,
                            dim.getWidth(), dim.getLenght());

                    if (closestWall != null && closestWall.optimalPosition != null) {
                        // Calculer la position le long du mur
                        Position wallPos = mainWindow.calculatePositionAlongWall(
                                closestWall, mouseWorldX, mouseWorldY, dim.getWidth(), dim.getLenght());

                        if (wallPos != null) {
                            // Validation simple : vérifier que les 4 coins restent dans la pièce
                            isValidHeatingElementPosition = mainWindow.validateHeatingElementPosition(
                                    wallPos.getX(), wallPos.getY(),
                                    dim.getWidth(), dim.getLenght(),
                                    closestWall.rotation);

                            // Mettre à jour la preview
                            previewHeatingX = wallPos.getX();
                            previewHeatingY = wallPos.getY();
                            previewHeatingRotation = closestWall.rotation;

                            // Toujours mettre à jour visuellement pour voir où il serait
                            mainWindow.editHeatingElementWithRotationNoHistory(
                                    dim.getWidth(),
                                    dim.getLenght(),
                                    wallPos.getX(),
                                    wallPos.getY(),
                                    closestWall.rotation);

                            if (isValidHeatingElementPosition) {
                                mainWindow.clearHeatingElementError();
                            }
                        } else {
                            isValidHeatingElementPosition = false;
                        }
                    } else {
                        isValidHeatingElementPosition = false;
                    }
                } else {
                    // Pièce rectangulaire : comportement normal
                    float newX = pos.getX() + worldDx;
                    float newY = pos.getY() + worldDy;

                    float roomWidth = mainWindow.getFurnitureWidth();
                    float roomHeight = mainWindow.getFurnitureHeight();

                    if (newX < 0) {
                        newX = 0;
                    } else if (newX + dim.getWidth() > roomWidth) {
                        newX = roomWidth - dim.getWidth();
                    }

                    if (newY < 0) {
                        newY = 0;
                    } else if (newY + dim.getLenght() > roomHeight) {
                        newY = roomHeight - dim.getLenght();
                    }

                    float snapThreshold = 5.0f;

                    if (Math.abs(newX) < snapThreshold) {
                        newX = 0;
                    } else if (Math.abs((newX + dim.getWidth()) - roomWidth) < snapThreshold) {
                        newX = roomWidth - dim.getWidth();
                    }

                    if (Math.abs(newY) < snapThreshold) {
                        newY = 0;
                    } else if (Math.abs((newY + dim.getLenght()) - roomHeight) < snapThreshold) {
                        newY = roomHeight - dim.getLenght();
                    }

                    float tolerance = 0.1f;
                    boolean touchesLeft = Math.abs(newX) < tolerance;
                    boolean touchesTop = Math.abs(newY) < tolerance;
                    boolean touchesRight = Math.abs((newX + dim.getWidth()) - roomWidth) < tolerance;
                    boolean touchesBottom = Math.abs((newY + dim.getLenght()) - roomHeight) < tolerance;

                    if (touchesLeft || touchesRight || touchesTop || touchesBottom) {
                        mainWindow.editHeatingElementSelectNoHistory(
                                dim.getWidth(),
                                dim.getLenght(),
                                newX,
                                newY);
                    }
                }
            }

            dragStartPoint = e.getPoint();
            repaint();
        } else if (selectedFurnitureId != -1) {
            float worldDx = dx / scale;
            float worldDy = -dy / scale;

            IFurnitureReadOnly furniture = mainWindow.getFurnitureInfo(selectedFurnitureId);
            if (furniture != null) {
                float newX = furniture.getPosition().getX() + worldDx;
                float newY = furniture.getPosition().getY() + worldDy;

                ca.ulaval.glo2004.utils.Dimension dim = furniture.getDimension();

                mainWindow.editFurnitureSelectNoHistory(dim.getWidth(), dim.getLenght(), newX, newY);
            }

            dragStartPoint = e.getPoint();
            repaint();
        } else if (isDraggingView) {
            // Déplacer la vue (pan) comme sur Google Maps
            offset.x += dx;
            offset.y += dy;

            dragStartPoint = e.getPoint();
            repaint();
        }
    }

    private void handleMouseMoved(MouseEvent e) {
        // Mettre à jour les coordonnées de la souris pour l'affichage
        float worldX = (e.getX() - offset.x) / scale;
        float worldY = mainWindow.getCoordinateReferenceHeight() - (e.getY() - offset.y) / scale;
        mainWindow.updateMouseCoordinates(worldX, worldY);

        // Changer le curseur si on survole un coin de redimensionnement
        if (mainWindow.isRoomIrregular() && !mainWindow.isInIrregularRoomEditMode()) {
            // Réutiliser worldX et worldY déjà calculés ci-dessus

            int corner = detectResizeCorner(worldX, worldY);
            if (corner != -1) {
                // Définir le curseur approprié selon le coin
                switch (corner) {
                    case 0: // Haut gauche
                        setCursor(Cursor.getPredefinedCursor(Cursor.NW_RESIZE_CURSOR));
                        break;
                    case 1: // Haut droit
                        setCursor(Cursor.getPredefinedCursor(Cursor.NE_RESIZE_CURSOR));
                        break;
                    case 2: // Bas gauche
                        setCursor(Cursor.getPredefinedCursor(Cursor.SW_RESIZE_CURSOR));
                        break;
                    case 3: // Bas droit
                        setCursor(Cursor.getPredefinedCursor(Cursor.SE_RESIZE_CURSOR));
                        break;
                }
                repaint();
                return;
            } else if (getCursor().getType() != Cursor.DEFAULT_CURSOR &&
                    getCursor().getType() != Cursor.HAND_CURSOR &&
                    getCursor().getType() != Cursor.MOVE_CURSOR) {
                setCursor(Cursor.getDefaultCursor());
            }
        }

        if (!heatingWireEditMode) {
            if (hoveredIntersection != null) {
                hoveredIntersection = null;
                repaint();
            }
            return;
        }

        Membrane membrane = mainWindow.getCurrentMembrane();
        if (membrane == null || membrane.getDimensions() == null) {
            if (hoveredIntersection != null) {
                hoveredIntersection = null;
                repaint();
            }
            return;
        }

        java.util.List<Intersection> list = membrane.getDimensions();
        Intersection previousHover = hoveredIntersection;
        hoveredIntersection = null;

        float closestDist2 = Float.MAX_VALUE;

        for (Intersection inter : list) {
            if (inter == null || inter.getPosition() == null)
                continue;

            float dx = worldX - inter.getPosition().getX();
            float dy = worldY - inter.getPosition().getY();
            float d2 = dx * dx + dy * dy;

            if (d2 < closestDist2) {
                closestDist2 = d2;
                hoveredIntersection = inter;
            }
        }

        if (hoveredIntersection != null) {
            float maxDistance = membrane.getSpacing() * 0.6f;
            if (Math.sqrt(closestDist2) > maxDistance) {
                hoveredIntersection = null;
            }
        }

        if (previousHover != hoveredIntersection) {
            repaint();
        }
    }

    private void handleMouseWheel(MouseWheelEvent e) {
        int mouseX = e.getX();
        int mouseY = e.getY();

        float worldXBefore = (mouseX - offset.x) / scale;
        float worldYBefore = (mouseY - offset.y) / scale;

        int rotation = e.getWheelRotation();

        if (rotation < 0)
            scale *= 1.1f;
        else
            scale /= 1.1f;

        scale = Math.max(0.1f, Math.min(scale, 10.0f));

        float newScreenX = worldXBefore * scale + offset.x;
        float newScreenY = worldYBefore * scale + offset.y;

        offset.x += (int) (mouseX - newScreenX);
        offset.y += (int) (mouseY - newScreenY);

        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawGrid(g2d);

        if (mainWindow.isRoomIrregular()) {
            drawIrregularRoom(g2d);
        } else {
            g2d.setColor(Color.BLACK);
            g2d.setStroke(new BasicStroke(3));
            int furnitureWidth = (int) (mainWindow.getFurnitureWidth() * scale);
            int furnitureHeight = (int) (mainWindow.getFurnitureHeight() * scale);
            g2d.drawRect(offset.x, offset.y, furnitureWidth, furnitureHeight);

            g2d.setColor(Color.DARK_GRAY);
            g2d.drawString(String.format("Pièce: %.1f x %.1f pouces",
                    mainWindow.getFurnitureWidth(), mainWindow.getFurnitureHeight()),
                    offset.x, offset.y - 10);
        }

        // Dessiner les poignées de redimensionnement pour les pièces irrégulières
        if (mainWindow.isRoomIrregular() && !mainWindow.isInIrregularRoomEditMode()) {
            List<Position> polygonPoints = mainWindow.getRoomPolygonPoints();
            if (polygonPoints != null && polygonPoints.size() >= 3) {
                float[] bounds = mainWindow.getRoomPolygonBounds();
                if (bounds != null) {
                    float minX = bounds[0];
                    float minY = bounds[1];
                    float maxX = bounds[2];
                    float maxY = bounds[3];

                    g2d.setColor(new Color(0, 120, 255, 200));
                    int handleSize = 8;

                    // Coin 0: haut gauche (minX, maxY)
                    int screenX0 = offset.x + (int) (minX * scale);
                    int screenY0 = offset.y + (int) ((mainWindow.getCoordinateReferenceHeight() - maxY) * scale);
                    g2d.fillRect(screenX0 - handleSize / 2, screenY0 - handleSize / 2, handleSize, handleSize);

                    // Coin 1: haut droit (maxX, maxY)
                    int screenX1 = offset.x + (int) (maxX * scale);
                    int screenY1 = offset.y + (int) ((mainWindow.getCoordinateReferenceHeight() - maxY) * scale);
                    g2d.fillRect(screenX1 - handleSize / 2, screenY1 - handleSize / 2, handleSize, handleSize);

                    // Coin 2: bas gauche (minX, minY)
                    int screenX2 = offset.x + (int) (minX * scale);
                    int screenY2 = offset.y + (int) ((mainWindow.getCoordinateReferenceHeight() - minY) * scale);
                    g2d.fillRect(screenX2 - handleSize / 2, screenY2 - handleSize / 2, handleSize, handleSize);

                    // Coin 3: bas droit (maxX, minY)
                    int screenX3 = offset.x + (int) (maxX * scale);
                    int screenY3 = offset.y + (int) ((mainWindow.getCoordinateReferenceHeight() - minY) * scale);
                    g2d.fillRect(screenX3 - handleSize / 2, screenY3 - handleSize / 2, handleSize, handleSize);

                    // Dessiner la boîte englobante en pointillés
                    g2d.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                            10.0f, new float[] { 5.0f, 5.0f }, 0.0f));
                    g2d.setColor(new Color(0, 120, 255, 100));
                    int boxWidth = screenX3 - screenX2;
                    int boxHeight = screenY2 - screenY0;
                    g2d.drawRect(screenX2, screenY0, boxWidth, boxHeight);
                    g2d.setStroke(new BasicStroke(1.0f));
                }
            }
        }

        List<IFurnitureReadOnly> furnitures = mainWindow.listFurniture();
        for (IFurnitureReadOnly furniture : furnitures) {
            drawFurniture(g2d, furniture, furniture.getId() == mainWindow.getSelectedFurnitureId());
        }

        List<IHeatingElementReadOnly> heatingElements = mainWindow.listHeatingElements();
        for (IHeatingElementReadOnly element : heatingElements) {
            drawHeatingElement(g2d, element, element.getId() == mainWindow.getSelectedHeatingElementId());
        }

        // Dessiner les thermostats
        List<ca.ulaval.glo2004.domain.IThermostatReadOnly> thermostats = mainWindow.getThermostats();
        for (ca.ulaval.glo2004.domain.IThermostatReadOnly thermostat : thermostats) {
            drawThermostat(g2d, thermostat);
        }

        // Dessiner la membrane (cadrillage interne) si elle existe
        drawMembrane(g2d);

        // Dessiner le fil chauffant basé sur cette membrane, si présent
        drawHeatingWire(g2d);

    }

    private void drawGrid(Graphics2D g2d) {
        g2d.setColor(new Color(230, 230, 230));
        g2d.setStroke(new BasicStroke(1));

        int gridSize = (int) (12 * scale);

        for (int x = offset.x; x < getWidth(); x += gridSize)
            g2d.drawLine(x, 0, x, getHeight());

        for (int y = offset.y; y < getHeight(); y += gridSize)
            g2d.drawLine(0, y, getWidth(), y);
    }

    private void drawFurniture(Graphics2D g2d, IFurnitureReadOnly furniture, boolean selected) {

        Position pos = furniture.getPosition();
        Dimension dim = furniture.getDimension();

        float roomHeight = mainWindow.getCoordinateReferenceHeight();

        int screenX = offset.x + (int) (pos.getX() * scale);
        int screenY = offset.y + (int) ((roomHeight - pos.getY() - dim.getLenght()) * scale);
        int width = (int) (dim.getWidth() * scale);
        int height = (int) (dim.getLenght() * scale);

        Color color = getFurnitureColor(furniture.getType().name());

        g2d.setColor(color);
        g2d.fillRect(screenX, screenY, width, height);

        if (selected) {
            g2d.setColor(Color.RED);
            g2d.setStroke(new BasicStroke(3));
        } else {
            g2d.setColor(Color.BLACK);
            g2d.setStroke(new BasicStroke(2));
        }
        g2d.drawRect(screenX, screenY, width, height);

        // ====== DRAIN (cercle) ======
        if (furniture.getIsDrain()) {
            Float localX = furniture.getDrainLocalX();
            Float localY = furniture.getDrainLocalY();

            if (localX != null && localY != null) {
                // position monde du drain = position meuble + position locale
                float drainWorldX = pos.getX() + localX;
                float drainWorldY = pos.getY() + localY;

                int drainScreenX = offset.x + (int) (drainWorldX * scale);
                int drainScreenY = offset.y + (int) ((roomHeight - drainWorldY) * scale);

                // Utiliser le diamètre réel du drain
                Float diameter = furniture.getDrainDiameter();
                float drainRadius = (diameter != null ? diameter : 2.0f) / 2.0f;
                int radiusPixels = (int) (drainRadius * scale);
                int dX = drainScreenX - radiusPixels;
                int dY = drainScreenY - radiusPixels;

                g2d.setColor(new Color(0, 0, 255, 180));
                g2d.fillOval(dX, dY, radiusPixels * 2, radiusPixels * 2);

                g2d.setColor(Color.BLUE.darker());
                g2d.setStroke(new BasicStroke(2));
                g2d.drawOval(dX, dY, radiusPixels * 2, radiusPixels * 2);
            }
        }
        // ============================

        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Arial", Font.BOLD, 12));
        String label = furniture.getType().name();
        FontMetrics fm = g2d.getFontMetrics();
        int textWidth = fm.stringWidth(label);
        int textHeight = fm.getHeight();
        g2d.drawString(label, screenX + (width - textWidth) / 2, screenY + (height + textHeight) / 2 - 3);

        g2d.setFont(new Font("Arial", Font.PLAIN, 10));
        String dimensions = String.format("%.1f x %.1f\"", dim.getWidth(), dim.getLenght());
        textWidth = g2d.getFontMetrics().stringWidth(dimensions);
        g2d.drawString(dimensions, screenX + (width - textWidth) / 2, screenY + height + 15);
    }

    private void drawHeatingElement(Graphics2D g2d, IHeatingElementReadOnly element, boolean selected) {
        Position pos = element.getPosition();
        Dimension dim = element.getDimension();
        float rotation = element.getRotation();

        if (pos == null || dim == null)
            return;

        float roomHeight = mainWindow.getCoordinateReferenceHeight();

        int innerCornerX = (int) (pos.getX() * scale + offset.x);
        int innerCornerY = (int) ((roomHeight - pos.getY()) * scale + offset.y);

        int width = (int) (dim.getWidth() * scale);
        int height = (int) (dim.getLenght() * scale);

        Graphics2D g2dCopy = (Graphics2D) g2d.create();

        // Appliquer la rotation autour du coin intérieur
        g2dCopy.rotate(-Math.toRadians(rotation), innerCornerX, innerCornerY);

        // Dessiner le rectangle (position Y inversée car on dessine vers le haut dans
        // le monde)
        int rectX = innerCornerX;
        int rectY = innerCornerY - height;

        // Choisir la couleur de remplissage
        g2dCopy.setColor(new Color(255, 200, 150, 200));
        g2dCopy.fillRect(rectX, rectY, width, height);

        // Choisir la couleur de la bordure en fonction de l'état du drag
        if (isDraggingHeatingElement && selected) {
            if (isValidHeatingElementPosition) {
                g2dCopy.setColor(new Color(0, 255, 0)); // VERT si position valide
            } else {
                g2dCopy.setColor(new Color(255, 0, 0)); // ROUGE si position invalide
            }
            g2dCopy.setStroke(new BasicStroke(3.0f)); // Bordure plus épaisse pendant le drag
        } else if (selected) {
            g2dCopy.setColor(Color.BLUE);
            g2dCopy.setStroke(new BasicStroke(2.0f));
        } else {
            g2dCopy.setColor(Color.RED);
            g2dCopy.setStroke(new BasicStroke(1.0f));
        }

        g2dCopy.drawRect(rectX, rectY, width, height);

        // Texte "CHAUFFANT"
        g2dCopy.setColor(Color.BLACK);
        g2dCopy.setFont(new Font("Arial", Font.BOLD, 12));
        String text = "CHAUFFANT";
        FontMetrics fm = g2dCopy.getFontMetrics();
        int textWidth = fm.stringWidth(text);
        int textHeight = fm.getHeight();
        int textX = rectX + (width - textWidth) / 2;
        int textY = rectY + (height + textHeight) / 2 - fm.getDescent();
        g2dCopy.drawString(text, textX, textY);

        // Afficher les dimensions
        String dimensions = String.format("%.1f\" x %.1f\"", dim.getWidth(), dim.getLenght());
        int dimWidth = fm.stringWidth(dimensions);
        int dimX = rectX + (width - dimWidth) / 2;
        int dimY = rectY + height + 15;
        g2dCopy.drawString(dimensions, dimX, dimY);

        g2dCopy.dispose();
    }

    private Color getFurnitureColor(String type) {
        switch (type) {
            case "Placard":
                return new Color(200, 200, 150);
            case "Armoire":
                return new Color(180, 140, 100);
            case "Douche":
                return new Color(150, 200, 255);
            case "Bain":
                return new Color(100, 180, 255);
            case "Toilette":
                return new Color(255, 230, 200);
            case "Vanite":
                return new Color(220, 180, 160);
            default:
                return new Color(200, 200, 200);
        }
    }

    /**
     * Dessine une pièce irrégulière (polygone)
     */
    private void drawIrregularRoom(Graphics2D g2d) {
        List<Position> points = mainWindow.getRoomPolygonPoints();
        if (points.isEmpty()) {
            g2d.setColor(Color.GRAY);
            g2d.drawString("Cliquez pour placer les points du polygone", offset.x, offset.y - 10);
            return;
        }

        float roomHeight = mainWindow.getCoordinateReferenceHeight();

        if (points.size() >= 2) {
            g2d.setColor(Color.BLACK);
            g2d.setStroke(new BasicStroke(3));

            for (int i = 0; i < points.size(); i++) {
                Position p1 = points.get(i);
                Position p2 = points.get((i + 1) % points.size());

                int x1 = offset.x + (int) (p1.getX() * scale);
                int y1 = offset.y + (int) ((roomHeight - p1.getY()) * scale);
                int x2 = offset.x + (int) (p2.getX() * scale);
                int y2 = offset.y + (int) ((roomHeight - p2.getY()) * scale);

                g2d.drawLine(x1, y1, x2, y2);
            }

            if (points.size() >= 3) {
                int[] xPoints = new int[points.size()];
                int[] yPoints = new int[points.size()];

                for (int i = 0; i < points.size(); i++) {
                    Position p = points.get(i);
                    xPoints[i] = offset.x + (int) (p.getX() * scale);
                    yPoints[i] = offset.y + (int) ((roomHeight - p.getY()) * scale);
                }

                g2d.setColor(new Color(200, 200, 255, 50));
                g2d.fillPolygon(xPoints, yPoints, points.size());
            }
        }

        for (int i = 0; i < points.size(); i++) {
            Position p = points.get(i);
            int screenX = offset.x + (int) (p.getX() * scale);
            int screenY = offset.y + (int) ((roomHeight - p.getY()) * scale);

            if (i == selectedPolygonPointIndex) {
                g2d.setColor(Color.RED);
                g2d.fillOval(screenX - 6, screenY - 6, 12, 12);
                g2d.setColor(Color.BLACK);
                g2d.setStroke(new BasicStroke(2));
                g2d.drawOval(screenX - 6, screenY - 6, 12, 12);
            } else {
                g2d.setColor(Color.BLUE);
                g2d.fillOval(screenX - 5, screenY - 5, 10, 10);
                g2d.setColor(Color.BLACK);
                g2d.setStroke(new BasicStroke(1));
                g2d.drawOval(screenX - 5, screenY - 5, 10, 10);
            }

            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.drawString(String.valueOf(i + 1), screenX + 8, screenY - 8);
        }

        // Dessiner la boîte englobante en pointillés
        if (points.size() >= 3) {
            float roomWidth = mainWindow.getFurnitureWidth();

            int boxX = offset.x;
            int boxY = offset.y;
            int boxWidth = (int) (roomWidth * scale);
            int boxHeight = (int) (roomHeight * scale);

            g2d.setColor(new Color(150, 150, 150));
            g2d.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10.0f, new float[] { 5.0f, 5.0f }, 0.0f));
            g2d.drawRect(boxX, boxY, boxWidth, boxHeight);

            // Dessiner le marqueur (0, 0) au coin inférieur gauche
            int zeroX = offset.x;
            int zeroY = offset.y + boxHeight;
            g2d.setColor(Color.RED);
            g2d.fillOval(zeroX - 4, zeroY - 4, 8, 8);
            g2d.setFont(new Font("Arial", Font.BOLD, 12));
            g2d.drawString("0, 0", zeroX + 8, zeroY + 5);
        }

        g2d.setColor(Color.DARK_GRAY);
        g2d.setFont(new Font("Arial", Font.PLAIN, 12));
        String info = String.format("Pièce irrégulière - %d points", points.size());
        if (points.size() < 3) {
            info += " (minimum 3 points requis)";
        }
        g2d.drawString(info, offset.x, offset.y - 10);
    }

    public void setScale(float scale) {
        this.scale = scale;
        repaint();
    }

    public float getScale() {
        return scale;
    }

    /**
     * Centre la vue sur la pièce actuelle (après normalisation)
     */
    public void centerViewOnRoom() {
        float roomWidth = mainWindow.getFurnitureWidth();
        float roomHeight = mainWindow.getFurnitureHeight();

        // Calculer l'offset pour centrer la pièce à l'écran
        int panelWidth = getWidth();
        int panelHeight = getHeight();

        // Centrer la pièce dans la vue
        offset.x = (panelWidth / 2) - (int) (roomWidth * scale / 2);
        offset.y = (panelHeight / 2) - (int) (roomHeight * scale / 2);

        // S'assurer qu'il y a une marge minimale
        if (offset.x < 50)
            offset.x = 50;
        if (offset.y < 50)
            offset.y = 50;

        repaint();
    }

    private void drawThermostat(Graphics2D g2d, ca.ulaval.glo2004.domain.IThermostatReadOnly thermostat) {
        Position pos = thermostat.getPosition();

        float roomHeight = mainWindow.getCoordinateReferenceHeight();

        int screenX = offset.x + (int) (pos.getX() * scale);
        int screenY = offset.y + (int) ((roomHeight - pos.getY()) * scale);
        int size = 20;

        int wallId = thermostat.getWallId();
        // Déterminer l'orientation en fonction du wallId pour pièce rectangulaire
        // 0=bottom, 1=right, 2=top, 3=left
        switch (wallId) {
            case 3: // left
                g2d.drawLine(screenX - size / 2, screenY, screenX + 20, screenY);
                break;
            case 1: // right
                g2d.drawLine(screenX + size / 2, screenY, screenX - 20, screenY);
                break;
            case 2: // bottom
                g2d.drawLine(screenX, screenY - size / 2, screenX, screenY + 20);
                break;
            case 0: // top
                g2d.drawLine(screenX, screenY + size / 2, screenX, screenY - 20);
                break;
        }

        g2d.setColor(new Color(255, 140, 0));
        g2d.fillOval(screenX - size / 2, screenY - size / 2, size, size);

        g2d.setColor(Color.BLACK);
        g2d.setStroke(new BasicStroke(2));
        g2d.drawOval(screenX - size / 2, screenY - size / 2, size, size);

        g2d.setColor(new Color(255, 140, 0));
        g2d.setStroke(new BasicStroke(3));

        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, 14));
        FontMetrics fm = g2d.getFontMetrics();
        String symbol = "T";
        int textWidth = fm.stringWidth(symbol);
        int textHeight = fm.getAscent();
        g2d.drawString(symbol, screenX - textWidth / 2, screenY + textHeight / 2 - 2);

        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Arial", Font.PLAIN, 10));
        String label = "Thermostat";
        int labelWidth = g2d.getFontMetrics().stringWidth(label);
        g2d.drawString(label, screenX - labelWidth / 2, screenY + size / 2 + 15);
    }

    /**
     * Dessine la membrane : chaque intersection comme un petit point.
     * - vert : intersection valide
     * - rouge : intersection invalide (là où le fil ne peut PAS aller)
     */
    private void drawMembrane(Graphics2D g2d) {
        if (!heatingWireEditMode) {
            return;
        }
        Membrane membrane = mainWindow.getCurrentMembrane();
        if (membrane == null || membrane.getDimensions() == null) {
            return;
        }

        java.util.List<Intersection> intersections = membrane.getDimensions();
        if (intersections.isEmpty()) {
            return;
        }

        float roomHeight = mainWindow.getCoordinateReferenceHeight();

        for (Intersection inter : intersections) {
            if (inter == null || inter.getPosition() == null)
                continue;

            float worldX = inter.getPosition().getX();
            float worldY = inter.getPosition().getY();

            int screenX = offset.x + (int) (worldX * scale);
            int screenY = offset.y + (int) ((roomHeight - worldY) * scale);

            int radius = 4; // petits points
            if (radius < 2)
                radius = 2;

            // Hover = couleur différente + un peu plus gros
            if (heatingWireEditMode && inter == hoveredIntersection) {
                g2d.setColor(new Color(255, 200, 0)); // jaune/orange
                int rHover = radius + 2;
                g2d.fillOval(screenX - rHover / 2, screenY - rHover / 2, rHover, rHover);
                continue; // on ne redessine pas derrière
            }

            if (inter.isValid()) {
                g2d.setColor(new Color(0, 180, 0)); // vert
            } else {
                g2d.setColor(new Color(200, 0, 0)); // rouge
            }

            g2d.fillOval(screenX - radius / 2, screenY - radius / 2, radius, radius);
        }
    }

    /**
     * Dessine le fil chauffant comme une polyline passant par les intersections
     * de HeatingWire.
     */
    private void drawHeatingWire(Graphics2D g2d) {
        IHeatingWireReadOnly wire = mainWindow.getCurrentHeatingWire();
        if (wire == null)
            return;

        java.util.List<Intersection> intersections = wire.getListOfIntersections();
        if (intersections == null || intersections.size() < 2)
            return;

        float roomHeight = mainWindow.getCoordinateReferenceHeight();

        // On définit juste l'épaisseur une fois
        g2d.setStroke(new BasicStroke(3));

        for (int i = 0; i < intersections.size() - 1; i++) {
            Intersection a = intersections.get(i);
            Intersection b = intersections.get(i + 1);

            if (a == null || b == null || a.getPosition() == null || b.getPosition() == null) {
                continue;
            }

            float ax = a.getPosition().getX();
            float ay = a.getPosition().getY();
            float bx = b.getPosition().getX();
            float by = b.getPosition().getY();

            // Point milieu du segment en coordonnées "monde"
            float mx = (ax + bx) / 2f;
            float my = (ay + by) / 2f;

            boolean onObstacle = mainWindow.isWirePointOnObstacle(mx, my);

            // Couleur du segment :
            // - orange si OK
            // - rouge si sur un obstacle
            if (onObstacle) {
                g2d.setColor(new Color(220, 0, 0)); // rouge
            } else {
                g2d.setColor(new Color(255, 140, 0)); // orange
            }

            int screenAx = offset.x + (int) (ax * scale);
            int screenAy = offset.y + (int) ((roomHeight - ay) * scale);
            int screenBx = offset.x + (int) (bx * scale);
            int screenBy = offset.y + (int) ((roomHeight - by) * scale);

            g2d.drawLine(screenAx, screenAy, screenBx, screenBy);
        }
        
        // === MODE MANUEL : Dessiner l'ancre sélectionnée et les directions possibles ===
        if (manualEditMode && manualWaitingSecondClick && manualAnchorIntersectionId != null) {
            // Trouver l'intersection ancre
            Intersection anchor = null;
            for (Intersection inter : intersections) {
                if (inter != null && inter.getId() == manualAnchorIntersectionId) {
                    anchor = inter;
                    break;
                }
            }
            
            if (anchor != null && anchor.getPosition() != null) {
                float ax = anchor.getPosition().getX();
                float ay = anchor.getPosition().getY();
                int screenAx = offset.x + (int) (ax * scale);
                int screenAy = offset.y + (int) ((roomHeight - ay) * scale);
                
                // Dessiner un cercle autour de l'ancre sélectionnée
                g2d.setColor(new Color(0, 255, 255, 200)); // cyan semi-transparent
                g2d.setStroke(new BasicStroke(3));
                int anchorRadius = 12;
                g2d.drawOval(screenAx - anchorRadius, screenAy - anchorRadius, 
                            anchorRadius * 2, anchorRadius * 2);
                
                // Dessiner un point au centre
                g2d.setColor(new Color(0, 255, 255));
                g2d.fillOval(screenAx - 4, screenAy - 4, 8, 8);
                
                // Dessiner les directions possibles (4 directions orthogonales)
                Membrane membrane = mainWindow.getCurrentMembrane();
                if (membrane != null && membrane.getDimensions() != null) {
                    float spacing = membrane.getSpacing();
                    
                    g2d.setColor(new Color(100, 255, 100, 150)); // vert clair semi-transparent
                    int dirRadius = 6;
                    
                    // Directions: haut, bas, gauche, droite
                    float[][] directions = {
                        {0, spacing},      // haut
                        {0, -spacing},     // bas
                        {-spacing, 0},     // gauche
                        {spacing, 0}       // droite
                    };
                    
                    for (float[] dir : directions) {
                        float targetX = ax + dir[0];
                        float targetY = ay + dir[1];
                        
                        // Vérifier si cette direction a une intersection valide
                        boolean hasValidTarget = false;
                        for (Intersection inter : membrane.getDimensions()) {
                            if (inter != null && inter.getPosition() != null) {
                                float dx = Math.abs(inter.getPosition().getX() - targetX);
                                float dy = Math.abs(inter.getPosition().getY() - targetY);
                                if (dx < spacing * 0.1f && dy < spacing * 0.1f) {
                                    hasValidTarget = true;
                                    break;
                                }
                            }
                        }
                        
                        if (hasValidTarget) {
                            int screenTargetX = offset.x + (int) (targetX * scale);
                            int screenTargetY = offset.y + (int) ((roomHeight - targetY) * scale);
                            
                            // Dessiner une ligne en pointillés vers la direction
                            g2d.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                                    10.0f, new float[] { 5.0f, 5.0f }, 0.0f));
                            g2d.drawLine(screenAx, screenAy, screenTargetX, screenTargetY);
                            
                            // Dessiner un petit cercle à la destination
                            g2d.fillOval(screenTargetX - dirRadius, screenTargetY - dirRadius, 
                                        dirRadius * 2, dirRadius * 2);
                        }
                    }
                }
            }
        }
    }

    public void setHeatingWireEditMode(boolean enabled) {
        this.heatingWireEditMode = enabled;
        if (!enabled) {
            hoveredIntersection = null;
            isDrawingHeatingWire = false;
        }
    }

    public boolean isHeatingWireEditMode() {
        return heatingWireEditMode;
    }

    /**
     * Gestion du clic en mode édition de fil chauffant.
     * On choisit l'intersection de membrane la plus proche.
     */
    private void handleHeatingWireClick(float worldX, float worldY) {
        ca.ulaval.glo2004.domain.Membrane membrane = mainWindow.getCurrentMembrane();
        if (membrane == null || membrane.getDimensions() == null)
            return;

        java.util.List<ca.ulaval.glo2004.domain.Intersection> list = membrane.getDimensions();
        if (list.isEmpty())
            return;

        ca.ulaval.glo2004.domain.Intersection closest = null;
        float closestDist2 = Float.MAX_VALUE;

        for (ca.ulaval.glo2004.domain.Intersection inter : list) {
            if (inter == null || inter.getPosition() == null)
                continue;

            float dx = worldX - inter.getPosition().getX();
            float dy = worldY - inter.getPosition().getY();
            float d2 = dx * dx + dy * dy;

            if (d2 < closestDist2) {
                closestDist2 = d2;
                closest = inter;
            }
        }

        if (closest == null)
            return;

        float maxDistance = membrane.getSpacing() * 0.6f;
        if (Math.sqrt(closestDist2) > maxDistance) {
            // clic trop loin d’une intersection → on ignore
            return;
        }

        // if (!closest.isValid()) {
        // System.out.println("[DrawingPanel] intersection invalide → fil interdit
        // ici");
        // return;
        // }

        mainWindow.appendHeatingWireIntersection(closest.getId());
    }

    private boolean manualEditMode = false;

    private Integer draggedAnchorIntersectionId = null; // point du fil sélectionné
    private Integer hoveredTargetIntersectionId = null; // intersection survolée (cible)

    public void setManualEditMode(boolean enabled) {
        manualEditMode = enabled;
        draggedAnchorIntersectionId = null;
        hoveredTargetIntersectionId = null;
        manualWaitingSecondClick = false;
        manualAnchorIntersectionId = null;
        repaint();
    }

    private int findClosestMembraneIntersectionId(int screenX, int screenY) {
        Membrane membrane = mainWindow.getCurrentMembrane();
        if (membrane == null || membrane.getDimensions() == null || membrane.getDimensions().isEmpty())
            return -1;

        float worldX = (screenX - offset.x) / scale;
        float worldY = mainWindow.getCoordinateReferenceHeight() - (screenY - offset.y) / scale;

        Intersection closest = null;
        float bestD2 = Float.MAX_VALUE;

        for (Intersection inter : membrane.getDimensions()) {
            if (inter == null || inter.getPosition() == null)
                continue;
            float dx = worldX - inter.getPosition().getX();
            float dy = worldY - inter.getPosition().getY();
            float d2 = dx * dx + dy * dy;
            if (d2 < bestD2) {
                bestD2 = d2;
                closest = inter;
            }
        }

        if (closest == null)
            return -1;

        float maxDistance = membrane.getSpacing() * 0.6f;
        if (Math.sqrt(bestD2) > maxDistance)
            return -1;

        return closest.getId();
    }

    private int findClosestHeatingWireIntersectionId(float worldX, float worldY) {
        IHeatingWireReadOnly wire = mainWindow.getCurrentHeatingWire();
        if (wire == null || wire.getListOfIntersections() == null)
            return -1;

        List<Intersection> list = wire.getListOfIntersections();
        if (list.isEmpty())
            return -1;

        Membrane membrane = mainWindow.getCurrentMembrane();
        float threshold = 2.0f; // fallback
        if (membrane != null)
            threshold = membrane.getSpacing() * 0.6f;

        Intersection closest = null;
        float bestD2 = Float.MAX_VALUE;

        for (Intersection inter : list) {
            if (inter == null || inter.getPosition() == null)
                continue;
            float dx = worldX - inter.getPosition().getX();
            float dy = worldY - inter.getPosition().getY();
            float d2 = dx * dx + dy * dy;
            if (d2 < bestD2) {
                bestD2 = d2;
                closest = inter;
            }
        }

        if (closest == null)
            return -1;
        if (Math.sqrt(bestD2) > threshold)
            return -1;

        return closest.getId();
    }

    private boolean isAdjacentGrid(Intersection a, Intersection b, float spacing) {
        if (a == null || b == null || a.getPosition() == null || b.getPosition() == null)
            return false;

        float dx = Math.abs(a.getPosition().getX() - b.getPosition().getX());
        float dy = Math.abs(a.getPosition().getY() - b.getPosition().getY());

        float eps = spacing * 0.15f; // tolérance
        boolean adjacentX = Math.abs(dx - spacing) <= eps && dy <= eps;
        boolean adjacentY = Math.abs(dy - spacing) <= eps && dx <= eps;
        return adjacentX || adjacentY;
    }

    private Intersection findIntersectionByIdInMembrane(int id) {
        Membrane membrane = mainWindow.getCurrentMembrane();
        if (membrane == null || membrane.getDimensions() == null)
            return null;

        for (Intersection it : membrane.getDimensions()) {
            if (it != null && it.getId() == id)
                return it;
        }
        return null;
    }

    private boolean isAdjacentGrid(Intersection a, Intersection b) {
        if (a == null || b == null || a.getPosition() == null || b.getPosition() == null)
            return false;

        Membrane membrane = mainWindow.getCurrentMembrane();
        if (membrane == null)
            return false;

        float spacing = membrane.getSpacing();
        if (spacing <= 0)
            return false;

        float dx = Math.abs(a.getPosition().getX() - b.getPosition().getX());
        float dy = Math.abs(a.getPosition().getY() - b.getPosition().getY());

        float eps = spacing * 0.15f;
        boolean adjacentX = Math.abs(dx - spacing) <= eps && dy <= eps;
        boolean adjacentY = Math.abs(dy - spacing) <= eps && dx <= eps;
        return adjacentX || adjacentY;
    }

}