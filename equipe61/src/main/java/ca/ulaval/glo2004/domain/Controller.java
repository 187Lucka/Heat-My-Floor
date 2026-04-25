package ca.ulaval.glo2004.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ca.ulaval.glo2004.domain.commands.AddHeatingElementCommand;
import ca.ulaval.glo2004.domain.commands.AddRoomPointCommand;
import ca.ulaval.glo2004.domain.commands.AddThermostatCommand;
import ca.ulaval.glo2004.domain.commands.CommandHistory;
import ca.ulaval.glo2004.domain.commands.DeleteFurnitureCommand;
import ca.ulaval.glo2004.domain.commands.DeleteHeatingElementCommand;
import ca.ulaval.glo2004.domain.commands.DeleteThermostatCommand;
import ca.ulaval.glo2004.domain.commands.RemoveRoomPointCommand;
import ca.ulaval.glo2004.domain.commands.ToggleRoomModeCommand;
import ca.ulaval.glo2004.domain.commands.UpdateFurnitureCommand;
import ca.ulaval.glo2004.domain.commands.UpdateFurnitureDrainCommand;
import ca.ulaval.glo2004.domain.commands.UpdateFurnitureTypeCommand;
import ca.ulaval.glo2004.domain.commands.UpdateHeatingElementCommand;
import ca.ulaval.glo2004.domain.commands.UpdateRoomDimensionsCommand;
import ca.ulaval.glo2004.domain.commands.UpdateRoomPointCommand;
import ca.ulaval.glo2004.domain.commands.UpdateThermostatCommand;
import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.FurnitureType;
import ca.ulaval.glo2004.utils.Position;
import ca.ulaval.glo2004.utils.RoomDimensions;

public class Controller {

    private Room[] rooms;
    private int nextfurnitureId = 1;
    private int nextHeatingElementId = 1;
    private int nextThermostatId = 1;
    private final CommandHistory commandHistory;

    public void autoRegenerate(int roomId) {
        Room room = findRoom(roomId);
        if (room != null) {
            room.autoRegenerateHeatingWireIfPossible();
        }
    }

    private final Map<Integer, RoomDimensions> roomDimensionsMap = new HashMap<>();

    public Controller() {
        this.commandHistory = new CommandHistory(this::autoRegenerateAllRooms);
        initializeDefaultRoom();
    }

    private void autoRegenerateAllRooms() {
        if (rooms == null) {
            return;
        }
        for (Room room : rooms) {
            if (room != null) {
                room.autoRegenerateHeatingWireIfPossible();
            }
        }
    }

    private void initializeDefaultRoom() {
        rooms = new Room[1];
        rooms[0] = new Room();
        rooms[0].setId(0);

        // Dimensions par défaut
        RoomDimensions dims = new RoomDimensions(400.0f, 300.0f);
        roomDimensionsMap.put(0, dims);

        List<Position> rectDims = new ArrayList<>();
        rectDims.add(new Position(dims.getWidth(), dims.getHeight()));
        rooms[0].setDimensions(rectDims);
    }

    public IRoomReadOnly[] getRoom() {
        if (rooms == null)
            return null;

        IRoomReadOnly[] result = new IRoomReadOnly[rooms.length];
        for (int i = 0; i < rooms.length; i++)
            result[i] = (IRoomReadOnly) rooms[i];
        return result;
    }

    public boolean setPiece(int id, List<Position> dimensions, List<Furniture> meubles, List<DiversElement> elements) {
        return true;
    }

    // ========== Management of furniture without drains ==========

    /**
     * @return the ID of the created piece of furniture, or -1 in case of error
     */
    public int addFurniture(int roomId,
            String type,
            float width,
            float depth,
            float x,
            float y,
            Float drainLocalX,
            Float drainLocalY) {

        Room room = findRoom(roomId);
        if (room == null)
            return -1;

        // Vérifier si la pièce est irrégulière et si le meuble est à l'intérieur
        if (room.isIrregular() && room.isValidPolygon()) {
            if (!isFurnitureInsideIrregularRoom(room, x, y, width, depth)) {
                return -1; // Le meuble n'est pas à l'intérieur du polygone
            }
        }

        // Vérifier les collisions avant d'ajouter
        if (checkFurnitureCollision(roomId, -1, x, y, width, depth)) {
            return -1; // Collision détectée
        }

        int furnitureId = nextfurnitureId++;

        Float finalDrainX = drainLocalX;
        Float finalDrainY = drainLocalY;

        FurnitureType fType = FurnitureType.valueOf(type);
        boolean shouldHaveDrainByType = fType == FurnitureType.Douche
                || fType == FurnitureType.Bain
                || fType == FurnitureType.Toilette;

        if (finalDrainX == null && finalDrainY == null && shouldHaveDrainByType) {
            finalDrainX = width / 2f;
            finalDrainY = depth / 2f;
        }

        ca.ulaval.glo2004.domain.commands.AddFurnitureCommand command = new ca.ulaval.glo2004.domain.commands.AddFurnitureCommand(
                room, furnitureId, type, width, depth, x, y, finalDrainX, finalDrainY);
        commandHistory.executeCommand(command);

        return furnitureId;
    }

    public int addFurnitureWithoutDrain(int roomId, String type, float width, float depth, float x, float y) {
        return addFurniture(roomId, type, width, depth, x, y, null, null);
    }

    public int addFurnitureWithCenterDrain(int roomId, String type, float width, float depth, float x, float y) {
        float drainX = width / 2f;
        float drainY = depth / 2f;
        return addFurniture(roomId, type, width, depth, x, y, drainX, drainY);
    }

    /**
     * @return the IMeubleReadOnly interface or null if not found
     */
    public IFurnitureReadOnly getFurnitureWithoutDrain(int roomId, int furnitureId) {
        Room room = findRoom(roomId);
        if (room == null)
            return null;

        for (Furniture fourniture : room.getFurnitureList()) {
            if (fourniture.getId() == furnitureId)
                return fourniture;
        }
        return null;
    }

    /**
     * @return liste des interfaces IMeubleReadOnly
     */
    public List<IFurnitureReadOnly> getFurnitures(int roomId) {
        Room room = findRoom(roomId);
        if (room == null)
            return new ArrayList<>();

        List<IFurnitureReadOnly> result = new ArrayList<>();
        for (Furniture fourniture : room.getFurnitureList()) {
            result.add(fourniture);
        }
        return result;
    }

    public IFurnitureReadOnly getFurniture(int roomId, int furnitureId) {
        Room room = findRoom(roomId);
        if (room == null)
            return null;

        for (Furniture furniture : room.getFurnitureList()) {
            if (furniture.getId() == furnitureId)
                return furniture;
        }
        return null;
    }

    /**
     * @return true if the modification was successful, false otherwise
     */
    public boolean updateFurnitureWithoutDrain(int roomId, int furnitureId, float largeur, float depth, float x,
            float y) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        boolean exists = false;
        for (Furniture fourniture : room.getFurnitureList()) {
            if (fourniture.getId() == furnitureId) {
                exists = true;
                break;
            }
        }

        if (!exists)
            return false;

        UpdateFurnitureCommand command = new UpdateFurnitureCommand(room, furnitureId, largeur, depth, x, y);
        commandHistory.executeCommand(command);

        return true;
    }

    public boolean updateFurnitureDrainPosition(int roomId, int furnitureId, float newLocalX, float newLocalY,
            float diameter) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        for (Furniture f : room.getFurnitureList()) {
            if (f.getId() == furnitureId && f.getIsDrain()) {

                Dimension dim = f.getDimension();
                // clamp dans le meuble
                float clampedX = Math.max(0, Math.min(newLocalX, dim.getWidth()));
                float clampedY = Math.max(0, Math.min(newLocalY, dim.getLenght()));

                UpdateFurnitureDrainCommand command = new UpdateFurnitureDrainCommand(room, furnitureId, clampedX,
                        clampedY, diameter);
                commandHistory.executeCommand(command);
                return true;
            }
        }
        return false;
    }

    /**
     * Modifie la position du drain sans enregistrer dans l'historique (pour le
     * drag)
     */
    public boolean updateFurnitureDrainPositionNoHistory(int roomId, int furnitureId, float newLocalX, float newLocalY,
            float diameter) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        for (Furniture f : room.getFurnitureList()) {
            if (f.getId() == furnitureId && f.getIsDrain()) {
                Dimension dim = f.getDimension();
                // clamp dans le meuble
                float clampedX = Math.max(0, Math.min(newLocalX, dim.getWidth()));
                float clampedY = Math.max(0, Math.min(newLocalY, dim.getLenght()));

                f.setDrainLocalPosition(clampedX, clampedY);
                f.setDrainDiameter(diameter);
                return true;
            }
        }
        return false;
    }

    /**
     * Enregistre une commande de modification du drain avec anciennes et nouvelles
     * valeurs (pour le drag)
     */
    public boolean recordDrainUpdate(int roomId, int furnitureId, float oldLocalX, float oldLocalY, float newLocalX,
            float newLocalY) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        for (Furniture f : room.getFurnitureList()) {
            if (f.getId() == furnitureId && f.getIsDrain()) {
                Dimension dim = f.getDimension();
                // clamp dans le meuble
                float clampedNewX = Math.max(0, Math.min(newLocalX, dim.getWidth()));
                float clampedNewY = Math.max(0, Math.min(newLocalY, dim.getLenght()));

                // Utiliser le diamètre actuel du drain
                Float currentDiameter = f.getDrainDiameter();
                if (currentDiameter == null)
                    currentDiameter = 2.0f;

                // Créer une commande qui réutilise les anciennes valeurs déjà connues
                UpdateFurnitureDrainCommand command = new UpdateFurnitureDrainCommand(room, furnitureId, clampedNewX,
                        clampedNewY, currentDiameter);

                // On doit d'abord restaurer l'ancienne position pour que la commande puisse la
                // sauvegarder
                f.setDrainLocalPosition(oldLocalX, oldLocalY);

                // Puis exécuter la commande qui va sauvegarder l'ancienne position et appliquer
                // la nouvelle
                commandHistory.executeCommand(command);
                return true;
            }
        }
        return false;
    }

    /**
     * Modifie un meuble sans enregistrer dans l'historique (pour le drag)
     * 
     * @return true if the modification was successful, false otherwise
     */
    public boolean updateFurnitureNoHistory(int roomId, int furnitureId, float largeur, float depth, float x, float y) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        // Vérifier si la pièce est irrégulière : le meuble doit rester entièrement dans
        // le polygone
        if (room.isIrregular() && room.isValidPolygon()) {
            if (!isFurnitureInsideIrregularRoom(room, x, y, largeur, depth)) {
                return false;
            }
        }

        // Vérifier les collisions avant de mettre à jour
        if (checkFurnitureCollision(roomId, furnitureId, x, y, largeur, depth)) {
            return false;
        }

        for (Furniture fourniture : room.getFurnitureList()) {
            if (fourniture.getId() == furnitureId) {
                fourniture.setDimension(new Dimension(depth, largeur));
                fourniture.setPosition(new Position(x, y));
                return true;
            }
        }
        return false;
    }

    /**
     * Enregistre une commande de modification avec anciennes et nouvelles valeurs
     * (pour le drag)
     * 
     * @return true if the command was registered successfully, false otherwise
     */
    public boolean recordFurnitureUpdate(int roomId, int furnitureId, float oldWidth, float oldDepth, float oldX,
            float oldY, float newWidth, float newDepth, float newX, float newY) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        UpdateFurnitureCommand command = new UpdateFurnitureCommand(
                room, furnitureId,
                oldWidth, oldDepth, oldX, oldY,
                newWidth, newDepth, newX, newY);
        commandHistory.executeCommand(command);

        return true;
    }

    /**
     * @return true if the modification was successful, false otherwise
     */
    public boolean updateFurnitureTypeWithoutDrain(int roomId, int furnitureId, String type) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        boolean exists = false;
        for (Furniture fourniture : room.getFurnitureList()) {
            if (fourniture.getId() == furnitureId) {
                exists = true;
                break;
            }
        }

        if (!exists)
            return false;

        UpdateFurnitureTypeCommand command = new UpdateFurnitureTypeCommand(room, furnitureId, type);
        commandHistory.executeCommand(command);

        return true;
    }

    /**
     * @return true if deletion was successful, false otherwise
     */
    public boolean deleteFurnitureWithoutDrain(int roomId, int furnitureId) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        boolean exists = false;
        for (Furniture fourniture : room.getFurnitureList()) {
            if (fourniture.getId() == furnitureId) {
                exists = true;
                break;
            }
        }

        if (!exists)
            return false;

        DeleteFurnitureCommand command = new DeleteFurnitureCommand(room, furnitureId);
        commandHistory.executeCommand(command);

        return true;
    }

    /**
     * @return l'ID du meuble sélectionné, ou -1 si aucun meuble trouvé
     */
    public int selectFurnitureWithoutDrain(int roomId, float x, float y) {
        Room room = findRoom(roomId);
        if (room == null)
            return -1;

        for (Furniture furniture : room.getFurnitureList()) {
            if (isInsideFurnitureArea(furniture, x, y))
                return furniture.getId();
        }
        return -1;
    }

    /**
     * @return the ID of the selected piece of furniture, or -1 if no furniture was
     *         found
     */
    public boolean furnitureExists(int roomId, int furnitureId) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;
        for (Furniture furniture : room.getFurnitureList()) {
            if (furniture.getId() == furnitureId)
                return true;
        }
        return false;
    }

    public boolean updateRoomDimensions(int roomId, float newWidth, float newHeight, float oldWidth, float oldHeight) {
        Room room = findRoom(roomId);
        if (room == null || newWidth <= 0 || newHeight <= 0)
            return false;

        RoomDimensions dimensions = roomDimensionsMap.get(roomId);
        UpdateRoomDimensionsCommand command = new UpdateRoomDimensionsCommand(room, dimensions, newWidth, newHeight,
                oldWidth, oldHeight);
        commandHistory.executeCommand(command);

        return true;
    }

    /**
     * Récupère les dimensions actuelles d'une pièce
     */
    public RoomDimensions getRoomDimensions(int roomId) {
        return roomDimensionsMap.get(roomId);
    }

    // ========== Management of heating elements ==========

    /**
     * @return l'ID de l'élément chauffant créé, ou -1 en cas d'erreur
     */
    public int addHeatingElement(int roomId, float width, float depth, float x, float y) {
        Room room = findRoom(roomId);
        if (room == null)
            return -1;

        RoomDimensions roomDims = roomDimensionsMap.get(roomId);
        if (roomDims == null)
            return -1;

        // Pour pièces régulières, vérifier que l'élément touche un mur
        if (!room.isIrregular()) {
            float roomWidth = roomDims.getWidth();
            float roomHeight = roomDims.getHeight();

            float tolerance = 0.1f;
            boolean touchesLeft = Math.abs(x) < tolerance;
            boolean touchesTop = Math.abs(y) < tolerance;
            boolean touchesRight = Math.abs((x + width) - roomWidth) < tolerance;
            boolean touchesBottom = Math.abs((y + depth) - roomHeight) < tolerance;

            if (!touchesLeft && !touchesRight && !touchesTop && !touchesBottom) {
                return -1;
            }
        } else {
            // Pour pièces irrégulières : toujours faire le placement automatique
            // La validation se fera après que l'élément soit placé contre le mur
            // Pas de validation ici car les coordonnées données sont juste un "point de
            // référence"
            // pour trouver le mur le plus proche
        }

        int heatingElementId = nextHeatingElementId++;
        AddHeatingElementCommand command = new AddHeatingElementCommand(room, heatingElementId, width, depth, x, y);
        commandHistory.executeCommand(command);

        if (!room.isIrregular()) {
            float roomWidth = roomDims.getWidth();
            float roomHeight = roomDims.getHeight();
            for (HeatingElement element : room.getHeatingElementsList()) {
                if (element.getId() == heatingElementId) {
                    element.updateAnchors(roomWidth, roomHeight);
                    break;
                }
            }
        }

        return heatingElementId;
    }

    /**
     * Ajoute un élément chauffant sur un mur spécifique
     * 
     * @return l'ID de l'élément chauffant créé, ou -1 en cas d'erreur
     */
    public int addHeatingElementOnWall(int roomId, float width, float depth, int wallId, float distanceOnWall) {
        Room room = findRoom(roomId);
        if (room == null)
            return -1;

        // Vérifier que le wallId est valide
        if (wallId < 0 || wallId >= room.getWallCount()) {
            return -1;
        }

        int heatingElementId = nextHeatingElementId++;

        // Créer la commande avec le mur spécifié
        AddHeatingElementCommand command = new AddHeatingElementCommand(
                room, heatingElementId, width, depth, wallId, distanceOnWall, 0, 0);
        commandHistory.executeCommand(command);

        return heatingElementId;
    }

    /**
     * @return l'interface IHeatingElementReadOnly ou null si non trouvé
     */
    public IHeatingElementReadOnly getHeatingElement(int roomId, int heatingElementId) {
        Room room = findRoom(roomId);
        if (room == null)
            return null;

        for (HeatingElement element : room.getHeatingElementsList()) {
            if (element.getId() == heatingElementId)
                return element;
        }
        return null;
    }

    /**
     * @return liste des interfaces IHeatingElementReadOnly
     */
    public List<IHeatingElementReadOnly> getHeatingElements(int roomId) {
        Room room = findRoom(roomId);
        if (room == null)
            return new ArrayList<>();

        List<IHeatingElementReadOnly> result = new ArrayList<>();
        for (HeatingElement element : room.getHeatingElementsList()) {
            result.add(element);
        }
        return result;
    }

    /**
     * Modifie un élément chauffant en le plaçant sur un mur spécifique
     * 
     * @return true si la modification a réussi, false sinon
     */
    public boolean updateHeatingElementOnWall(int roomId, int heatingElementId,
            float width, float depth,
            int wallId, float distanceOnWall) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        // Vérifier que le wallId est valide
        if (wallId < 0 || wallId >= room.getWallCount()) {
            return false;
        }

        // Calculer la position sur le mur
        float[] positionData = room.calculatePositionOnWall(wallId, distanceOnWall, width, depth);
        float x = positionData[0];
        float y = positionData[1];
        float rotation = positionData[2];

        // Valider que l'élément reste dans la pièce
        if (room.isIrregular() && !validateHeatingElementPosition(roomId, x, y, width, depth, rotation)) {
            return false;
        }

        // Créer la commande de mise à jour
        UpdateHeatingElementCommand command = new UpdateHeatingElementCommand(
                room, heatingElementId, width, depth, x, y, rotation, wallId, distanceOnWall);
        commandHistory.executeCommand(command);

        return true;
    }

    /**
     * @return true si la modification a réussi, false sinon
     */
    public boolean updateHeatingElement(int roomId, int heatingElementId, float width, float depth, float x, float y) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        HeatingElement element = null;
        for (HeatingElement h : room.getHeatingElementsList()) {
            if (h.getId() == heatingElementId) {
                element = h;
                break;
            }
        }

        if (element == null)
            return false;

        // Si pièce irrégulière, validation différente
        if (room.isIrregular()) {
            // Trouver le mur actuel de l'élément (avant modification)
            Position currentPos = element.getPosition();
            Dimension currentDim = element.getDimension();
            float currentRotation = element.getRotation();

            Room.WallSegment currentWall = room.findClosestWallAndPosition(
                    currentPos.getX() + currentDim.getWidth() / 2,
                    currentPos.getY() + currentDim.getLenght() / 2,
                    currentDim.getWidth(),
                    currentDim.getLenght());

            if (currentWall == null)
                return false;

            // Vérifier si les nouvelles dimensions peuvent tenir sur le mur actuel
            if (width > currentWall.wallLength) {
                // Trop grand pour ce mur, ajuster
                width = currentWall.wallLength;
            }

            // Recalculer la position sur le MÊME mur avec les nouvelles dimensions
            Position newPos = room.calculateOptimalHeatingPosition(
                    currentWall.point1,
                    currentWall.point2,
                    width,
                    depth,
                    currentWall.wallLength,
                    currentWall.rotation);

            if (newPos == null)
                return false;

            // Vérifier que l'élément reste dans la pièce avec les nouvelles dimensions
            if (!validateHeatingElementPosition(roomId, newPos.getX(), newPos.getY(), width, depth, currentRotation)) {
                // Essayer de réduire la profondeur
                float maxDepth = depth;
                for (float testDepth = depth - 1; testDepth >= 10; testDepth -= 1) {
                    if (validateHeatingElementPosition(roomId, newPos.getX(), newPos.getY(), width, testDepth,
                            currentRotation)) {
                        depth = testDepth;
                        break;
                    }
                }

                // Vérifier à nouveau
                if (!validateHeatingElementPosition(roomId, newPos.getX(), newPos.getY(), width, depth,
                        currentRotation)) {
                    return false;
                }
            }

            // Mettre à jour l'élément
            element.setDimension(new Dimension(depth, width));
            element.setPosition(newPos);
            element.setRotation(currentRotation);

            UpdateHeatingElementCommand command = new UpdateHeatingElementCommand(
                    room, heatingElementId, width, depth, newPos.getX(), newPos.getY());
            commandHistory.executeCommand(command);

            return true;
        }

        // Pièce rectangulaire : validation normale
        RoomDimensions roomDims = roomDimensionsMap.get(roomId);
        if (roomDims == null)
            return false;

        float roomWidth = roomDims.getWidth();
        float roomHeight = roomDims.getHeight();

        if (x < 0 || y < 0 || x + width > roomWidth || y + depth > roomHeight) {
            return false;
        }

        float tolerance = 0.1f;
        boolean touchesLeft = Math.abs(x) < tolerance;
        boolean touchesTop = Math.abs(y) < tolerance;
        boolean touchesRight = Math.abs((x + width) - roomWidth) < tolerance;
        boolean touchesBottom = Math.abs((y + depth) - roomHeight) < tolerance;

        if (!touchesLeft && !touchesRight && !touchesTop && !touchesBottom) {
            return false;
        }

        UpdateHeatingElementCommand command = new UpdateHeatingElementCommand(room, heatingElementId, width, depth, x,
                y);
        commandHistory.executeCommand(command);

        element.updateAnchors(roomWidth, roomHeight);

        return true;
    }

    /**
     * Valide qu'un élément chauffant avec rotation reste entièrement dans la pièce
     * irrégulière
     */
    public boolean validateHeatingElementPosition(int roomId, float x, float y,
            float width, float depth, float rotation) {
        Room room = findRoom(roomId);
        if (room == null || !room.isIrregular())
            return true;

        // Marge de tolérance pour éviter les faux négatifs dus aux imprécisions de
        // calcul
        // Cette petite marge (2 pouces) permet de placer l'élément contre les murs
        // sans que le système détecte un coin comme étant "en dehors" alors qu'il est
        // visuellement dedans
        float TOLERANCE_MARGIN = 2.0f;

        // Calculer les 4 coins de l'élément avec rotation
        double angleRad = Math.toRadians(rotation);
        float[][] corners = new float[4][2];

        // Coin 0: position (coin intérieur)
        corners[0][0] = x;
        corners[0][1] = y;

        // Coin 1: + largeur le long du mur
        corners[1][0] = (float) (x + width * Math.cos(angleRad));
        corners[1][1] = (float) (y + width * Math.sin(angleRad));

        // Coin 2: + largeur + profondeur (coin opposé)
        corners[2][0] = (float) (x + width * Math.cos(angleRad) - depth * Math.sin(angleRad));
        corners[2][1] = (float) (y + width * Math.sin(angleRad) + depth * Math.cos(angleRad));

        // Coin 3: + profondeur perpendiculaire
        corners[3][0] = (float) (x - depth * Math.sin(angleRad));
        corners[3][1] = (float) (y + depth * Math.cos(angleRad));

        // Vérifier que tous les coins restent à l'intérieur avec tolérance
        // On applique une légère réduction vers l'intérieur de l'élément pour la
        // validation
        float centerX = (corners[0][0] + corners[1][0] + corners[2][0] + corners[3][0]) / 4;
        float centerY = (corners[0][1] + corners[1][1] + corners[2][1] + corners[3][1]) / 4;

        for (float[] corner : corners) {
            // Calculer un point légèrement décalé vers le centre pour la validation
            float dx = corner[0] - centerX;
            float dy = corner[1] - centerY;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);

            if (dist > 0) {
                float ratio = Math.max(0, (dist - TOLERANCE_MARGIN)) / dist;
                float adjustedX = centerX + dx * ratio;
                float adjustedY = centerY + dy * ratio;

                if (!room.isPointInsidePolygon(adjustedX, adjustedY)) {
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * Modifie un élément chauffant sans enregistrer dans l'historique (pour le
     * drag)
     */
    public boolean updateHeatingElementNoHistory(int roomId, int heatingElementId, float width, float depth, float x,
            float y) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        for (HeatingElement element : room.getHeatingElementsList()) {
            if (element.getId() == heatingElementId) {
                element.setDimension(new Dimension(depth, width));
                element.setPosition(new Position(x, y));
                return true;
            }
        }
        return false;
    }

    /**
     * Enregistre une commande de modification avec anciennes et nouvelles valeurs
     * (pour le drag)
     */
    public boolean recordHeatingElementUpdate(int roomId, int heatingElementId, float oldWidth, float oldDepth,
            float oldX, float oldY, float newWidth, float newDepth, float newX, float newY) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        UpdateHeatingElementCommand command = new UpdateHeatingElementCommand(
                room, heatingElementId,
                oldWidth, oldDepth, oldX, oldY,
                newWidth, newDepth, newX, newY);
        commandHistory.executeCommand(command);

        return true;
    }

    /**
     * @return true si la suppression a réussi, false sinon
     */
    public boolean deleteHeatingElement(int roomId, int heatingElementId) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        boolean exists = false;
        for (HeatingElement element : room.getHeatingElementsList()) {
            if (element.getId() == heatingElementId) {
                exists = true;
                break;
            }
        }

        if (!exists)
            return false;

        DeleteHeatingElementCommand command = new DeleteHeatingElementCommand(room, heatingElementId);
        commandHistory.executeCommand(command);

        return true;
    }

    /**
     * @return l'ID de l'élément chauffant sélectionné, ou -1 si aucun trouvé
     */
    public int selectHeatingElement(int roomId, float x, float y) {
        Room room = findRoom(roomId);
        if (room == null)
            return -1;

        for (HeatingElement element : room.getHeatingElementsList()) {
            if (isInsideHeatingElementArea(element, x, y))
                return element.getId();
        }
        return -1;
    }

    /**
     * @return true si l'élément chauffant existe
     */
    public boolean heatingElementExists(int roomId, int heatingElementId) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;
        for (HeatingElement element : room.getHeatingElementsList()) {
            if (element.getId() == heatingElementId)
                return true;
        }
        return false;
    }

    // ========== Management of Thermostats ==========

    /**
     * Ajoute un thermostat sur un mur de la pièce
     * 
     * @param wallId         L'ID du mur sur lequel positionner le thermostat (0-3
     *                       pour rectangulaire, 0-N pour irrégulière)
     * @param distanceOnWall Distance depuis le début du mur (en pouces)
     * @return L'ID du thermostat créé
     */
    public int addThermostat(int roomId, int wallId, float distanceOnWall) {
        Room room = findRoom(roomId);
        if (room == null)
            return -1;

        int thermostatId = nextThermostatId++;
        AddThermostatCommand command = new AddThermostatCommand(
                room, thermostatId, wallId, distanceOnWall);
        commandHistory.executeCommand(command);

        return thermostatId;
    }

    /**
     * Obtient un thermostat par son ID
     * 
     * @return l'interface IThermostatReadOnly ou null si non trouvé
     */
    public IThermostatReadOnly getThermostat(int roomId, int thermostatId) {
        Room room = findRoom(roomId);
        if (room == null)
            return null;

        for (Thermostat t : room.getThermostatsList()) {
            if (t.getId() == thermostatId)
                return t;
        }
        return null;
    }

    /**
     * Obtient la liste de tous les thermostats de la pièce
     * 
     * @return liste des interfaces IThermostatReadOnly
     */
    public List<IThermostatReadOnly> getThermostats(int roomId) {
        Room room = findRoom(roomId);
        if (room == null)
            return new ArrayList<>();

        List<IThermostatReadOnly> result = new ArrayList<>();
        for (Thermostat t : room.getThermostatsList()) {
            result.add(t);
        }
        return result;
    }

    /**
     * Déplace un thermostat le long d'un mur
     * 
     * @return true si la modification a réussi, false sinon
     */
    public boolean updateThermostat(int roomId, int thermostatId, int wallId, float distanceOnWall) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        UpdateThermostatCommand command = new UpdateThermostatCommand(
                room, thermostatId, wallId, distanceOnWall);
        commandHistory.executeCommand(command);
        return true;
    }

    /**
     * Met à jour la position du thermostat sans historique (pour le drag)
     */
    public void updateThermostatNoHistory(int roomId, int thermostatId, int wallId, float distanceOnWall) {
        Room room = findRoom(roomId);
        if (room == null)
            return;

        for (Thermostat t : room.getThermostatsList()) {
            if (t.getId() == thermostatId) {
                t.setWallId(wallId);
                t.setDistanceOnWall(distanceOnWall);

                // Recalculer la position
                float[] posData = room.calculateThermostatPositionOnWall(wallId, distanceOnWall);
                t.setPosition(new ca.ulaval.glo2004.utils.Position(posData[0], posData[1]));
                break;
            }
        }
    }

    /**
     * Supprime un thermostat
     * 
     * @return true si la suppression a réussi, false sinon
     */
    public boolean deleteThermostat(int roomId, int thermostatId) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        DeleteThermostatCommand command = new DeleteThermostatCommand(room, thermostatId);
        commandHistory.executeCommand(command);
        return true;
    }

    /**
     * Sélectionne un thermostat à partir d'une position (x, y)
     * 
     * @return l'ID du thermostat sélectionné, ou -1 si aucun
     */
    public int selectThermostat(int roomId, float x, float y, float tolerance) {
        Room room = findRoom(roomId);
        if (room == null)
            return -1;

        for (Thermostat t : room.getThermostatsList()) {
            Position pos = t.getPosition();
            float dx = pos.getX() - x;
            float dy = pos.getY() - y;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);

            if (distance <= tolerance) {
                return t.getId();
            }
        }
        return -1;
    }

    /**
     * Vérifie si un thermostat existe
     * 
     * @return true si le thermostat existe
     */
    public boolean thermostatExists(int roomId, int thermostatId) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;
        for (Thermostat t : room.getThermostatsList()) {
            if (t.getId() == thermostatId)
                return true;
        }
        return false;
    }

    // ========== Méthodes Undo/Redo ==========

    /**
     * Vérifie si on peut annuler une action
     */
    public boolean canUndo() {
        return commandHistory.canUndo();
    }

    /**
     * Vérifie si on peut refaire une action
     */
    public boolean canRedo() {
        return commandHistory.canRedo();
    }

    /**
     * Annule la dernière action
     */
    public void undo() {
        commandHistory.undo();
    }

    /**
     * Refait la dernière action annulée
     */
    public void redo() {
        commandHistory.redo();
    }

    // ========== Gestion des pièces et des projets ==========

    /**
     * Crée une nouvelle pièce avec des dimensions par défaut
     * 
     * @return l'ID de la nouvelle pièce
     */
    public int createNewRoom(float width, float height) {
        int newRoomCount = rooms.length + 1;
        Room[] newRooms = new Room[newRoomCount];
        System.arraycopy(rooms, 0, newRooms, 0, rooms.length);

        Room newRoom = new Room();
        int newRoomId = rooms.length;
        newRoom.setId(newRoomId);

        RoomDimensions dims = new RoomDimensions(width, height);
        roomDimensionsMap.put(newRoomId, dims);

        List<Position> rectDims = new ArrayList<>();
        rectDims.add(new Position(width, height));
        newRoom.setDimensions(rectDims);

        newRooms[newRoomCount - 1] = newRoom;
        rooms = newRooms;

        return newRoomId;
    }

    /**
     * Supprime toutes les pièces et crée un nouveau projet vide
     */
    public void createNewProject() {
        rooms = new Room[1];
        rooms[0] = new Room();
        rooms[0].setId(0);
        rooms[0].setDimensions(new ArrayList<>());
        roomDimensionsMap.clear();
        roomDimensionsMap.put(0, new RoomDimensions(400.0f, 300.0f));
        commandHistory.clear();
        nextfurnitureId = 1;
        nextHeatingElementId = 1;
    }

    /**
     * Charge un projet depuis un fichier
     */
    public boolean loadProject(String filePath) {
        java.io.BufferedReader reader = null;
        try {
            reader = new java.io.BufferedReader(new java.io.FileReader(filePath));
            StringBuilder jsonContent = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                jsonContent.append(line.trim());
            }
            reader.close();

            String json = jsonContent.toString();

            // Extraire nextFurnitureId
            String nextFurnitureIdStr = extractJsonValue(json, "nextFurnitureId");
            if (nextFurnitureIdStr != null) {
                nextfurnitureId = Integer.parseInt(nextFurnitureIdStr);
            }

            // Extraire nextHeatingElementId
            String nextHeatingIdStr = extractJsonValue(json, "nextHeatingElementId");
            if (nextHeatingIdStr != null) {
                nextHeatingElementId = Integer.parseInt(nextHeatingIdStr);
            }

            // Extraire nextThermostatId
            String nextThermostatIdStr = extractJsonValue(json, "nextThermostatId");
            if (nextThermostatIdStr != null) {
                nextThermostatId = Integer.parseInt(nextThermostatIdStr);
            }

            // Extraire le tableau rooms
            String roomsArray = extractJsonArray(json, "rooms");
            if (roomsArray == null) {
                System.err.println("Aucune pièce trouvée dans le fichier");
                return false;
            }

            // Parser chaque pièce
            String[] roomObjects = splitJsonObjects(roomsArray);
            rooms = new Room[roomObjects.length];
            roomDimensionsMap.clear();
            commandHistory.clear();

            for (int i = 0; i < roomObjects.length; i++) {
                String roomJson = roomObjects[i];

                Room room = new Room();

                String idStr = extractJsonValue(roomJson, "id");
                int roomId = idStr != null ? Integer.parseInt(idStr) : i;
                room.setId(roomId);

                // Charger le flag isIrregular
                String isIrregularStr = extractJsonValue(roomJson, "isIrregular");
                boolean isIrregular = isIrregularStr != null && Boolean.parseBoolean(isIrregularStr);
                room.setIrregular(isIrregular);

                String widthStr = extractJsonValue(roomJson, "width");
                String heightStr = extractJsonValue(roomJson, "height");
                float width = widthStr != null ? Float.parseFloat(widthStr) : 400.0f;
                float height = heightStr != null ? Float.parseFloat(heightStr) : 300.0f;
                RoomDimensions dims = new RoomDimensions(width, height);
                roomDimensionsMap.put(roomId, dims);

                // Synchroniser Room.dimensions avec les dims chargées
                List<Position> rectDims = new ArrayList<>();
                rectDims.add(new Position(width, height));
                room.setDimensions(rectDims);

                // Charger les points du polygone pour les pièces irrégulières
                if (isIrregular) {
                    String polygonArray = extractJsonArray(roomJson, "polygonPoints");
                    if (polygonArray != null && !polygonArray.trim().isEmpty()) {
                        String[] pointObjects = splitJsonObjects(polygonArray);
                        for (String pointJson : pointObjects) {
                            if (pointJson.trim().isEmpty())
                                continue;

                            float px = Float.parseFloat(extractJsonValue(pointJson, "x"));
                            float py = Float.parseFloat(extractJsonValue(pointJson, "y"));
                            room.addPolygonPoint(new Position(px, py));
                        }
                        // Normaliser le polygone après avoir chargé tous les points
                        room.normalizePolygonToOrigin();
                    }
                }

                String furnituresArray = extractJsonArray(roomJson, "furnitures");
                if (furnituresArray != null && !furnituresArray.trim().isEmpty()) {
                    String[] furnitureObjects = splitJsonObjects(furnituresArray);
                    for (String furnitureJson : furnitureObjects) {
                        if (furnitureJson.trim().isEmpty())
                            continue;

                        int fId = Integer.parseInt(extractJsonValue(furnitureJson, "id"));
                        String type = extractJsonValue(furnitureJson, "type").replace("\"", "");
                        float x = Float.parseFloat(extractJsonValue(furnitureJson, "x"));
                        float y = Float.parseFloat(extractJsonValue(furnitureJson, "y"));
                        float fWidth = Float.parseFloat(extractJsonValue(furnitureJson, "width"));
                        float depth = Float.parseFloat(extractJsonValue(furnitureJson, "depth"));

                        Furniture furniture = new Furniture();
                        furniture.setId(fId);
                        furniture.setType(FurnitureType.valueOf(type));
                        furniture.setPosition(new Position(x, y));
                        furniture.setDimension(new Dimension(depth, fWidth));

                        // Charger les informations du drain si présentes
                        String hasDrainStr = extractJsonValue(furnitureJson, "hasDrain");
                        if (hasDrainStr != null && hasDrainStr.equals("true")) {
                            float drainX = Float.parseFloat(extractJsonValue(furnitureJson, "drainLocalX"));
                            float drainY = Float.parseFloat(extractJsonValue(furnitureJson, "drainLocalY"));
                            furniture.setDrainLocalPosition(drainX, drainY);

                            String drainDiameterStr = extractJsonValue(furnitureJson, "drainDiameter");
                            if (drainDiameterStr != null && !drainDiameterStr.isEmpty()) {
                                furniture.setDrainDiameter(Float.parseFloat(drainDiameterStr));
                            }
                        } else {
                            furniture.setIsDrain(false);
                        }

                        room.getFurnitureList().add(furniture);
                    }
                }

                String heatingArray = extractJsonArray(roomJson, "heatingElements");
                if (heatingArray != null && !heatingArray.trim().isEmpty()) {
                    String[] heatingObjects = splitJsonObjects(heatingArray);
                    for (String heatingJson : heatingObjects) {
                        if (heatingJson.trim().isEmpty())
                            continue;

                        int hId = Integer.parseInt(extractJsonValue(heatingJson, "id"));
                        float x = Float.parseFloat(extractJsonValue(heatingJson, "x"));
                        float y = Float.parseFloat(extractJsonValue(heatingJson, "y"));
                        float hWidth = Float.parseFloat(extractJsonValue(heatingJson, "width"));
                        float depth = Float.parseFloat(extractJsonValue(heatingJson, "depth"));

                        HeatingElement element = new HeatingElement();
                        element.setId(hId);
                        element.setPosition(new Position(x, y));
                        element.setDimension(new Dimension(depth, hWidth));
                        element.updateAnchors(width, height);

                        room.getHeatingElementsList().add(element);
                    }
                }

                // Charger les thermostats
                String thermostatsArray = extractJsonArray(roomJson, "thermostats");
                if (thermostatsArray != null && !thermostatsArray.trim().isEmpty()) {
                    String[] thermostatObjects = splitJsonObjects(thermostatsArray);
                    for (String thermostatJson : thermostatObjects) {
                        if (thermostatJson.trim().isEmpty())
                            continue;

                        int tId = Integer.parseInt(extractJsonValue(thermostatJson, "id"));
                        int wallId = Integer.parseInt(extractJsonValue(thermostatJson, "wallId"));
                        float distanceOnWall = Float.parseFloat(extractJsonValue(thermostatJson, "distanceOnWall"));
                        float x = Float.parseFloat(extractJsonValue(thermostatJson, "x"));
                        float y = Float.parseFloat(extractJsonValue(thermostatJson, "y"));

                        Thermostat thermostat = new Thermostat();
                        thermostat.setId(tId);
                        thermostat.setWallId(wallId);
                        thermostat.setDistanceOnWall(distanceOnWall);
                        thermostat.setPosition(new Position(x, y));

                        room.getThermostatsList().add(thermostat);
                    }
                }

                // Charger l'espacement de la membrane
                String membraneSpacingStr = extractJsonValue(roomJson, "membraneSpacing");
                float membraneSpacing = membraneSpacingStr != null ? Float.parseFloat(membraneSpacingStr) : 6.0f;

                // Charger le fil chauffant
                String heatingWireContent = extractJsonObject(roomJson, "heatingWire");
                if (heatingWireContent != null && !heatingWireContent.equals("null")
                        && !heatingWireContent.trim().isEmpty()) {
                    String intersectionsArray = extractJsonArray(heatingWireContent, "intersections");
                    if (intersectionsArray != null && !intersectionsArray.trim().isEmpty()) {
                        // Créer la membrane avec le bon espacement
                        if (room.getMembrane() == null) {
                            room.generateMembrane(membraneSpacing);
                        }

                        // Récupérer la longueur sauvegardée du fil
                        String wireLengthStr = extractJsonValue(heatingWireContent, "length");
                        float wireLength = wireLengthStr != null ? Float.parseFloat(wireLengthStr)
                                : (width * height * 0.8f);

                        HeatingWire wire = new HeatingWire(wireLength);

                        String[] intersectionObjects = splitJsonObjects(intersectionsArray);
                        int loadedCount = 0;
                        for (String intersectionJson : intersectionObjects) {
                            if (intersectionJson.trim().isEmpty())
                                continue;

                            // Récupérer les coordonnées sauvegardées
                            float savedX = Float.parseFloat(extractJsonValue(intersectionJson, "x"));
                            float savedY = Float.parseFloat(extractJsonValue(intersectionJson, "y"));

                            // Trouver l'intersection correspondante dans la membrane
                            Intersection foundIntersection = findClosestIntersection(room, savedX, savedY);
                            if (foundIntersection != null) {
                                wire.addIntersection(foundIntersection);
                                loadedCount++;
                            } else {
                                System.out.println("[Controller] Intersection non trouvée pour position (" + savedX
                                        + ", " + savedY + ")");
                            }
                        }

                        room.setHeatingWire(wire);
                        System.out.println("[Controller] Fil chauffant chargé avec " + loadedCount + " intersections");
                    }
                }

                rooms[i] = room;
            }

            System.out.println("Projet chargé depuis: " + filePath);
            System.out.println("Nombre de pièces: " + rooms.length);
            if (rooms.length > 0) {
                System.out.println("Nombre de meubles dans la pièce 0: " + rooms[0].getFurnitureList().size());
            }

            return true;
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement: " + e.getMessage());
            e.printStackTrace();
            return false;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Extrait une valeur d'un objet JSON
     */
    private String extractJsonValue(String json, String key) {
        String searchKey = "\"" + key + "\":";
        int startIndex = json.indexOf(searchKey);
        if (startIndex == -1)
            return null;

        startIndex += searchKey.length();
        while (startIndex < json.length() && Character.isWhitespace(json.charAt(startIndex))) {
            startIndex++;
        }

        if (startIndex >= json.length())
            return null;

        char firstChar = json.charAt(startIndex);
        if (firstChar == '"') {
            int endIndex = json.indexOf('"', startIndex + 1);
            return json.substring(startIndex, endIndex + 1);
        } else if (firstChar == '[') {
            return null;
        } else if (firstChar == '{') {
            return null;
        } else {
            int endIndex = startIndex;
            while (endIndex < json.length()) {
                char c = json.charAt(endIndex);
                if (c == ',' || c == '}' || c == ']' || Character.isWhitespace(c)) {
                    break;
                }
                endIndex++;
            }
            return json.substring(startIndex, endIndex);
        }
    }

    /**
     * Extrait un tableau JSON
     */
    private String extractJsonArray(String json, String key) {
        String searchKey = "\"" + key + "\":";
        int startIndex = json.indexOf(searchKey);
        if (startIndex == -1)
            return null;

        startIndex = json.indexOf('[', startIndex);
        if (startIndex == -1)
            return null;

        int bracketCount = 1;
        int endIndex = startIndex + 1;

        while (endIndex < json.length() && bracketCount > 0) {
            char c = json.charAt(endIndex);
            if (c == '[')
                bracketCount++;
            else if (c == ']')
                bracketCount--;
            endIndex++;
        }

        return json.substring(startIndex + 1, endIndex - 1);
    }

    /**
     * Sépare un tableau JSON en objets individuels
     */
    private String[] splitJsonObjects(String arrayContent) {
        if (arrayContent == null || arrayContent.trim().isEmpty()) {
            return new String[0];
        }

        java.util.List<String> objects = new java.util.ArrayList<>();
        int braceCount = 0;
        int startIndex = -1;

        for (int i = 0; i < arrayContent.length(); i++) {
            char c = arrayContent.charAt(i);

            if (c == '{') {
                if (braceCount == 0) {
                    startIndex = i;
                }
                braceCount++;
            } else if (c == '}') {
                braceCount--;
                if (braceCount == 0 && startIndex != -1) {
                    objects.add(arrayContent.substring(startIndex, i + 1));
                    startIndex = -1;
                }
            }
        }

        return objects.toArray(new String[0]);
    }

    /**
     * Extrait un objet JSON
     */
    private String extractJsonObject(String json, String key) {
        String searchKey = "\"" + key + "\":";
        int startIndex = json.indexOf(searchKey);
        if (startIndex == -1)
            return null;

        startIndex += searchKey.length();
        while (startIndex < json.length() && Character.isWhitespace(json.charAt(startIndex))) {
            startIndex++;
        }

        if (startIndex >= json.length())
            return null;

        // Vérifier si c'est null
        if (json.substring(startIndex, Math.min(startIndex + 4, json.length())).equals("null")) {
            return "null";
        }

        // Sinon extraire l'objet
        if (json.charAt(startIndex) != '{')
            return null;

        int braceCount = 1;
        int endIndex = startIndex + 1;

        while (endIndex < json.length() && braceCount > 0) {
            char c = json.charAt(endIndex);
            if (c == '{')
                braceCount++;
            else if (c == '}')
                braceCount--;
            endIndex++;
        }

        return json.substring(startIndex, endIndex);
    }

    /**
     * Trouve l'intersection la plus proche d'une position donnée dans la membrane
     * de la pièce
     */
    private Intersection findClosestIntersection(Room room, float targetX, float targetY) {
        Membrane membrane = room.getMembrane();
        if (membrane == null || membrane.getDimensions() == null) {
            return null;
        }

        Intersection closest = null;
        float minDistance = Float.MAX_VALUE;
        float tolerance = 0.5f; // Tolérance de 0.5 pouce

        for (Intersection inter : membrane.getDimensions()) {
            if (inter == null || inter.getPosition() == null)
                continue;

            float dx = inter.getPosition().getX() - targetX;
            float dy = inter.getPosition().getY() - targetY;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);

            if (distance < minDistance && distance < tolerance) {
                minDistance = distance;
                closest = inter;
            }
        }

        return closest;
    }

    /**
     * Sauvegarde le projet actuel
     */
    public boolean saveProject(String filePath) {
        java.io.FileWriter writer = null;
        try {
            writer = new java.io.FileWriter(filePath);

            writer.write("{\n");
            writer.write("  \"version\": \"1.0\",\n");
            writer.write("  \"rooms\": [\n");

            for (int i = 0; i < rooms.length; i++) {
                Room room = rooms[i];
                RoomDimensions dims = roomDimensionsMap.get(room.getId());

                writer.write("    {\n");
                writer.write("      \"id\": " + room.getId() + ",\n");
                writer.write("      \"isIrregular\": " + room.isIrregular() + ",\n");
                writer.write("      \"width\": " + (dims != null ? dims.getWidth() : 400.0f) + ",\n");
                writer.write("      \"height\": " + (dims != null ? dims.getHeight() : 300.0f) + ",\n");

                // Sauvegarder les points du polygone pour les pièces irrégulières
                if (room.isIrregular()) {
                    writer.write("      \"polygonPoints\": [\n");
                    List<Position> points = room.getPolygonPoints();
                    for (int j = 0; j < points.size(); j++) {
                        Position p = points.get(j);
                        if (j > 0) {
                            writer.write(",\n");
                        }
                        writer.write("        {\"x\": " + p.getX() + ", \"y\": " + p.getY() + "}");
                    }
                    writer.write("\n      ],\n");
                } else {
                    writer.write("      \"polygonPoints\": [],\n");
                }

                writer.write("      \"furnitures\": [\n");
                List<Furniture> furnitures = room.getFurnitureList();
                for (int j = 0; j < furnitures.size(); j++) {
                    Furniture f = furnitures.get(j);
                    if (j > 0) {
                        writer.write(",\n");
                    }
                    writer.write("        {\n");
                    writer.write("          \"id\": " + f.getId() + ",\n");
                    writer.write("          \"type\": \"" + f.getType().name() + "\",\n");
                    writer.write("          \"x\": " + f.getPosition().getX() + ",\n");
                    writer.write("          \"y\": " + f.getPosition().getY() + ",\n");
                    writer.write("          \"width\": " + f.getDimension().getWidth() + ",\n");
                    writer.write("          \"depth\": " + f.getDimension().getLenght());
                    if (f.hasDrain()) {
                        writer.write(",\n");
                        writer.write("          \"hasDrain\": true,\n");
                        writer.write("          \"drainLocalX\": " + f.getDrainLocalX() + ",\n");
                        writer.write("          \"drainLocalY\": " + f.getDrainLocalY());
                        if (f.getDrainDiameter() != null) {
                            writer.write(",\n");
                            writer.write("          \"drainDiameter\": " + f.getDrainDiameter());
                        }
                    }
                    writer.write("\n        }");
                }
                writer.write("\n      ],\n");

                writer.write("      \"heatingElements\": [\n");
                List<HeatingElement> elements = room.getHeatingElementsList();
                for (int j = 0; j < elements.size(); j++) {
                    HeatingElement e = elements.get(j);
                    if (j > 0) {
                        writer.write(",\n");
                    }
                    writer.write("        {\n");
                    writer.write("          \"id\": " + e.getId() + ",\n");
                    writer.write("          \"x\": " + e.getPosition().getX() + ",\n");
                    writer.write("          \"y\": " + e.getPosition().getY() + ",\n");
                    writer.write("          \"width\": " + e.getDimension().getWidth() + ",\n");
                    writer.write("          \"depth\": " + e.getDimension().getLenght() + "\n");
                    writer.write("        }");
                }
                writer.write("\n      ],\n");

                // Sauvegarder les thermostats
                writer.write("      \"thermostats\": [\n");
                List<Thermostat> thermostats = room.getThermostatsList();
                for (int j = 0; j < thermostats.size(); j++) {
                    Thermostat t = thermostats.get(j);
                    if (j > 0) {
                        writer.write(",\n");
                    }
                    writer.write("        {\n");
                    writer.write("          \"id\": " + t.getId() + ",\n");
                    writer.write("          \"wallId\": " + t.getWallId() + ",\n");
                    writer.write("          \"distanceOnWall\": " + t.getDistanceOnWall() + ",\n");
                    writer.write("          \"x\": " + t.getPosition().getX() + ",\n");
                    writer.write("          \"y\": " + t.getPosition().getY() + "\n");
                    writer.write("        }");
                }
                writer.write("\n      ],\n");

                // Sauvegarder l'espacement de la membrane
                writer.write("      \"membraneSpacing\": ");
                Membrane membrane = room.getMembrane();
                if (membrane != null) {
                    writer.write(String.valueOf(membrane.getSpacing()));
                } else {
                    writer.write("6.0");
                }
                writer.write(",\n");

                // Sauvegarder le fil chauffant
                writer.write("      \"heatingWire\": ");
                IHeatingWireReadOnly wire = room.getHeatingWire();
                if (wire != null && wire.getListOfIntersections() != null && !wire.getListOfIntersections().isEmpty()) {
                    writer.write("{\n");
                    writer.write("        \"length\": " + wire.getLength() + ",\n");
                    writer.write("        \"intersections\": [\n");
                    List<Intersection> intersections = wire.getListOfIntersections();
                    for (int j = 0; j < intersections.size(); j++) {
                        Intersection inter = intersections.get(j);
                        if (j > 0) {
                            writer.write(",\n");
                        }
                        writer.write("          {\n");
                        writer.write("            \"id\": " + inter.getId() + ",\n");
                        writer.write("            \"x\": " + inter.getPosition().getX() + ",\n");
                        writer.write("            \"y\": " + inter.getPosition().getY() + ",\n");
                        writer.write("            \"isValid\": " + inter.isValid() + "\n");
                        writer.write("          }");
                    }
                    writer.write("\n        ]\n");
                    writer.write("      }\n");
                } else {
                    writer.write("null\n");
                }
                writer.write("    }");

                writer.write("    }");
                if (i < rooms.length - 1) {
                    writer.write(",");
                }
                writer.write("\n");
            }

            writer.write("  ],\n");
            writer.write("  \"nextFurnitureId\": " + nextfurnitureId + ",\n");
            writer.write("  \"nextHeatingElementId\": " + nextHeatingElementId + ",\n");
            writer.write("  \"nextThermostatId\": " + nextThermostatId + "\n");
            writer.write("}\n");

            writer.flush();
            writer.close();

            System.out.println("Projet sauvegardé dans: " + filePath);
            System.out.println("Nombre de pièces: " + rooms.length);
            if (rooms.length > 0) {
                System.out.println("Nombre de meubles dans la pièce 0: " + rooms[0].getFurnitureList().size());
            }

            return true;
        } catch (Exception e) {
            System.err.println("Erreur lors de la sauvegarde: " + e.getMessage());
            e.printStackTrace();
            return false;
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Retourne le nombre de pièces dans le projet
     */
    public int getRoomCount() {
        return rooms != null ? rooms.length : 0;
    }

    // ========== Private utility methods ==========

    private Room findRoom(int roomId) {
        if (rooms == null)
            return null;
        for (Room furniture : rooms) {
            if (furniture != null && furniture.getId() == roomId)
                return furniture;
        }
        return null;
    }

    private boolean isInsideFurnitureArea(Furniture furniture, float x, float y) {
        Position pos = furniture.getPosition();
        Dimension dim = furniture.getDimension();

        if (pos == null || dim == null)
            return false;

        return x >= pos.getX() && x <= pos.getX() + dim.getWidth() &&
                y >= pos.getY() && y <= pos.getY() + dim.getLenght();
    }

    private boolean isInsideHeatingElementArea(HeatingElement element, float x, float y) {
        Position pos = element.getPosition();
        Dimension dim = element.getDimension();

        if (pos == null || dim == null)
            return false;

        float rotation = element.getRotation();

        // Si pas de rotation, utiliser la détection simple
        if (Math.abs(rotation) < 0.1f) {
            return x >= pos.getX() && x <= pos.getX() + dim.getWidth() &&
                    y >= pos.getY() && y <= pos.getY() + dim.getLenght();
        }

        // Avec rotation : utiliser une zone rectangulaire englobante élargie
        // Plus simple et plus facile à cliquer
        float cornerX = pos.getX();
        float cornerY = pos.getY();

        double angleRad = Math.toRadians(rotation);

        // Calculer les 4 coins du rectangle tourné
        float[] cornersX = new float[4];
        float[] cornersY = new float[4];

        // Coin 0: position (coin intérieur)
        cornersX[0] = cornerX;
        cornersY[0] = cornerY;

        // Coin 1: + largeur le long du mur
        cornersX[1] = (float) (cornerX + dim.getWidth() * Math.cos(angleRad));
        cornersY[1] = (float) (cornerY + dim.getWidth() * Math.sin(angleRad));

        // Coin 2: + largeur + profondeur (coin opposé)
        cornersX[2] = (float) (cornerX + dim.getWidth() * Math.cos(angleRad) - dim.getLenght() * Math.sin(angleRad));
        cornersY[2] = (float) (cornerY + dim.getWidth() * Math.sin(angleRad) + dim.getLenght() * Math.cos(angleRad));

        // Coin 3: + profondeur perpendiculaire
        cornersX[3] = (float) (cornerX - dim.getLenght() * Math.sin(angleRad));
        cornersY[3] = (float) (cornerY + dim.getLenght() * Math.cos(angleRad));

        // Trouver la bounding box
        float minX = Math.min(Math.min(cornersX[0], cornersX[1]), Math.min(cornersX[2], cornersX[3]));
        float maxX = Math.max(Math.max(cornersX[0], cornersX[1]), Math.max(cornersX[2], cornersX[3]));
        float minY = Math.min(Math.min(cornersY[0], cornersY[1]), Math.min(cornersY[2], cornersY[3]));
        float maxY = Math.max(Math.max(cornersY[0], cornersY[1]), Math.max(cornersY[2], cornersY[3]));

        // Ajouter une marge de 5 unités pour faciliter la sélection
        float margin = 5.0f;
        return x >= minX - margin && x <= maxX + margin &&
                y >= minY - margin && y <= maxY + margin;
    }

    /**
     * Vérifie si deux rectangles se chevauchent (collision)
     */
    private boolean rectanglesOverlap(float x1, float y1, float w1, float h1,
            float x2, float y2, float w2, float h2) {
        return !(x1 + w1 <= x2 || x2 + w2 <= x1 ||
                y1 + h1 <= y2 || y2 + h2 <= y1);
    }

    /**
     * Vérifie si un meuble entre en collision avec d'autres meubles
     */
    private boolean checkFurnitureCollision(int roomId, int furnitureId, float x, float y, float width, float depth) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        for (Furniture f : room.getFurnitureList()) {
            if (f.getId() == furnitureId)
                continue;

            Position pos = f.getPosition();
            Dimension dim = f.getDimension();

            if (rectanglesOverlap(x, y, width, depth,
                    pos.getX(), pos.getY(), dim.getWidth(), dim.getLenght())) {
                return true;
            }
        }
        return false;
    }

    // ========== Gestion des pièces irrégulières ==========

    /**
     * Bascule une pièce entre mode rectangulaire et mode irrégulier
     */
    public boolean toggleRoomMode(int roomId) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        ToggleRoomModeCommand command = new ToggleRoomModeCommand(room);
        commandHistory.executeCommand(command);
        return true;
    }

    /**
     * Ajoute un point au polygone d'une pièce irrégulière
     */
    public boolean addRoomPoint(int roomId, float x, float y) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        Position point = new Position(x, y);
        AddRoomPointCommand command = new AddRoomPointCommand(room, point);
        commandHistory.executeCommand(command);
        return true;
    }

    /**
     * Supprime un point du polygone d'une pièce irrégulière
     */
    public boolean removeRoomPoint(int roomId, int pointIndex) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        if (pointIndex < 0 || pointIndex >= room.getPolygonPoints().size()) {
            return false;
        }

        RemoveRoomPointCommand command = new RemoveRoomPointCommand(room, pointIndex);
        commandHistory.executeCommand(command);
        return true;
    }

    /**
     * Met à jour la position d'un point du polygone
     */
    public boolean updateRoomPoint(int roomId, int pointIndex, float x, float y) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        if (pointIndex < 0 || pointIndex >= room.getPolygonPoints().size()) {
            return false;
        }

        Position newPosition = new Position(x, y);
        UpdateRoomPointCommand command = new UpdateRoomPointCommand(room, pointIndex, newPosition);
        commandHistory.executeCommand(command);
        return true;
    }

    /**
     * Met à jour un point sans enregistrer dans l'historique (pour le drag)
     */
    public boolean updateRoomPointNoHistory(int roomId, int pointIndex, float x, float y) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        Position newPosition = new Position(x, y);
        boolean success = room.updatePolygonPoint(pointIndex, newPosition);

        if (success) {
            // Mettre à jour les éléments chauffants sur les murs affectés
            room.updateHeatingElementsOnWall(pointIndex);
        }

        return success;
    }

    /**
     * Vérifie si la pièce est irrégulière
     */
    public boolean isRoomIrregular(int roomId) {
        Room room = findRoom(roomId);
        return room != null && room.isIrregular();
    }

    /**
     * Vérifie si un point du polygone peut être déplacé sans problème
     */
    public boolean canMovePolygonPoint(int roomId, int pointIndex, float newX, float newY) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;
        return room.canMovePolygonPoint(pointIndex, newX, newY);
    }

    /**
     * Trouve le mur le plus proche pour un élément chauffant dans une pièce
     * irrégulière
     */
    public Room.WallSegment findClosestWallForHeatingElement(int roomId, float clickX, float clickY,
            float elementWidth, float elementDepth) {
        Room room = findRoom(roomId);
        if (room == null || !room.isIrregular())
            return null;

        return room.findClosestWallAndPosition(clickX, clickY, elementWidth, elementDepth);
    }

    /**
     * Trouve le mur du polygone le plus proche pour un thermostat
     */
    public Room.ThermostatWallInfo findClosestWallForThermostat(int roomId, float mouseX, float mouseY) {
        Room room = findRoom(roomId);
        if (room == null)
            return null;

        return room.findClosestWallForThermostat(mouseX, mouseY);
    }

    /**
     * Calcule la position le long d'un mur donné
     */
    public Position calculatePositionAlongWall(int roomId, Room.WallSegment wall,
            float mouseX, float mouseY,
            float elementWidth, float elementDepth) {
        Room room = findRoom(roomId);
        if (room == null || !room.isIrregular())
            return null;

        return room.calculatePositionAlongWall(wall, mouseX, mouseY, elementWidth, elementDepth);
    }

    /**
     * Met à jour un élément chauffant avec rotation, sans historique (pour le drag)
     */
    public boolean editHeatingElementWithRotationNoHistory(int roomId, int heatingElementId,
            float width, float depth,
            float x, float y, float rotation) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        for (HeatingElement element : room.getHeatingElementsList()) {
            if (element.getId() == heatingElementId) {
                element.setDimension(new Dimension(depth, width));
                element.setPosition(new Position(x, y));
                element.setRotation(rotation);
                return true;
            }
        }
        return false;
    }

    /**
     * Ajuste les dimensions d'un élément chauffant pour qu'il reste dans la pièce
     * irrégulière
     * Retourne les dimensions ajustées
     */
    public float[] adjustHeatingElementDimensions(int roomId, int heatingElementId,
            float requestedWidth, float requestedDepth) {
        Room room = findRoom(roomId);
        if (room == null || !room.isIrregular()) {
            return new float[] { requestedWidth, requestedDepth };
        }

        HeatingElement element = null;
        for (HeatingElement h : room.getHeatingElementsList()) {
            if (h.getId() == heatingElementId) {
                element = h;
                break;
            }
        }

        if (element == null) {
            return new float[] { requestedWidth, requestedDepth };
        }

        Position pos = element.getPosition();
        float rotation = element.getRotation();

        // Trouver le mur sur lequel l'élément est placé
        Room.WallSegment currentWall = room.findClosestWallAndPosition(
                pos.getX(), pos.getY(), element.getDimension().getWidth(), element.getDimension().getLenght());

        if (currentWall == null) {
            return new float[] { requestedWidth, requestedDepth };
        }

        // La largeur ne peut pas dépasser la longueur du mur
        float maxWidth = currentWall.wallLength;
        float adjustedWidth = Math.min(requestedWidth, maxWidth);

        // La profondeur est limitée pour ne pas sortir de la pièce
        // Test avec plusieurs points le long de l'élément
        float adjustedDepth = requestedDepth;
        float testStep = adjustedWidth / 10; // Tester 10 points

        for (float testOffset = 0; testOffset <= adjustedWidth; testOffset += testStep) {
            // Calculer la position du point test
            double angleRad = Math.toRadians(rotation);
            float testX = (float) (pos.getX() + testOffset * Math.cos(angleRad) - adjustedDepth * Math.sin(angleRad));
            float testY = (float) (pos.getY() + testOffset * Math.sin(angleRad) + adjustedDepth * Math.cos(angleRad));

            // Si le point sort, réduire la profondeur
            if (!room.isPointInsidePolygon(testX, testY)) {
                // Réduire progressivement jusqu'à ce que ça rentre
                for (float depth = adjustedDepth - 1; depth > 5; depth -= 1) {
                    testX = (float) (pos.getX() + testOffset * Math.cos(angleRad) - depth * Math.sin(angleRad));
                    testY = (float) (pos.getY() + testOffset * Math.sin(angleRad) + depth * Math.cos(angleRad));
                    if (room.isPointInsidePolygon(testX, testY)) {
                        adjustedDepth = Math.min(adjustedDepth, depth);
                        break;
                    }
                }
            }
        }

        return new float[] { adjustedWidth, adjustedDepth };
    }

    /**
     * Récupère les points du polygone d'une pièce
     */
    public List<Position> getRoomPolygonPoints(int roomId) {
        Room room = findRoom(roomId);
        if (room == null)
            return new ArrayList<>();
        return new ArrayList<>(room.getPolygonPoints());
    }

    /**
     * Récupère les limites de la boîte englobante du polygone d'une pièce
     * 
     * @return [minX, minY, maxX, maxY] ou null si la pièce n'existe pas
     */
    public float[] getRoomPolygonBounds(int roomId) {
        Room room = findRoom(roomId);
        if (room == null)
            return null;
        return room.getPolygonBounds();
    }

    /**
     * Sélectionne un point du polygone proche des coordonnées données
     */
    public int selectRoomPoint(int roomId, float x, float y, float threshold) {
        Room room = findRoom(roomId);
        if (room == null || !room.isIrregular())
            return -1;

        List<Position> points = room.getPolygonPoints();
        for (int i = 0; i < points.size(); i++) {
            Position p = points.get(i);
            float dx = p.getX() - x;
            float dy = p.getY() - y;
            float distanceSquared = dx * dx + dy * dy;

            if (distanceSquared <= threshold * threshold) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Finalise la création d'une pièce irrégulière (ferme le polygone)
     */
    public boolean finalizeIrregularRoom(int roomId) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        if (!room.isValidPolygon()) {
            return false;
        }

        // Normaliser le polygone pour que le point (0,0) soit en bas à gauche de la
        // boîte englobante
        room.normalizePolygonToOrigin();

        // Le polygone est valide, on peut le considérer comme finalisé
        return true;
    }

    /**
     * Vérifie si un meuble est à l'intérieur d'une pièce irrégulière
     */
    private boolean isFurnitureInsideIrregularRoom(Room room, float x, float y, float width, float depth) {
        if (!room.isIrregular() || !room.isValidPolygon()) {
            return false;
        }

        // Vérifier les 4 coins du meuble
        boolean topLeft = room.isPointInsidePolygon(x, y);
        boolean topRight = room.isPointInsidePolygon(x + width, y);
        boolean bottomLeft = room.isPointInsidePolygon(x, y + depth);
        boolean bottomRight = room.isPointInsidePolygon(x + width, y + depth);

        // Le meuble doit être entièrement à l'intérieur
        return topLeft && topRight && bottomLeft && bottomRight;
    }

    // ========== Gestion des murs pour éléments chauffants ==========

    /**
     * @return le nombre de murs de la pièce
     */
    public int getWallCount(int roomId) {
        Room room = findRoom(roomId);
        if (room == null)
            return 0;
        return room.getWallCount();
    }

    /**
     * @return le nom du mur pour l'affichage
     */
    public String getWallName(int roomId, int wallId) {
        Room room = findRoom(roomId);
        if (room == null)
            return "";
        return room.getWallName(wallId);
    }

    /**
     * @return la longueur d'un mur en pouces
     */
    public float getWallLength(int roomId, int wallId) {
        Room room = findRoom(roomId);
        if (room == null)
            return 0;
        return room.getWallLength(wallId);
    }

    /**
     * Modifie la longueur d'un mur d'une pièce irrégulière
     */
    public boolean updateWallLength(int roomId, int wallId, float newLength) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;
        return room.updateWallLength(wallId, newLength);
    }

    /**
     * Détecte automatiquement le mur sur lequel se trouve un élément chauffant
     */
    public int detectHeatingElementWall(int roomId, int heatingElementId) {
        Room room = findRoom(roomId);
        if (room == null)
            return -1;

        HeatingElement element = room.getHeatingElementById(heatingElementId);
        if (element == null)
            return -1;

        float posX = element.getPosition().getX();
        float posY = element.getPosition().getY();
        float width = element.getDimension().getWidth();
        float depth = element.getDimension().getLenght();

        return room.detectWallFromPosition(posX, posY, width, depth);
    }

    // ========== Accès lecture seule à la membrane et au fil chauffant ==========

    public Membrane getMembrane(int roomId) {
        Room room = findRoom(roomId);
        if (room == null) {
            return null;
        }
        return room.getMembrane();
    }

    public IHeatingWireReadOnly getHeatingWire(int roomId) {
        Room room = findRoom(roomId);
        if (room == null) {
            return null;
        }
        return room.getHeatingWire();
    }
    
    public void setManualWireEditMode(int roomId, boolean enabled) {
        Room room = findRoom(roomId);
        if (room != null) {
            room.setManualWireEditMode(enabled);
        }
    }

    // ========== Gestion de la membrane et du fil chauffant ==========
    public void generateMembrane(int roomId, float spacingInInches) {
        Room room = findRoom(roomId);
        if (room == null) {
            System.out.println("[Controller] generateMembrane : room = null");
            return;
        }
        room.generateMembrane(spacingInInches);
    }

    public void generateHeatingWire(int roomId, float wireLengthInInches) {
        Room room = findRoom(roomId);
        if (room == null) {
            return;
        }
        room.generateHeatingWire(wireLengthInInches);
    }

    public void resetHeatingWire(int roomId) {
        Room room = findRoom(roomId);
        if (room == null) {
            System.out.println("[Controller] resetHeatingWire : room introuvable");
            return;
        }
        room.resetHeatingWire();
    }

    public boolean isPointOnObstacle(int roomId, Position pos) {
        Room room = findRoom(roomId);
        if (room == null) {
            return false;
        }
        return room.isPointOnObstacle(pos);
    }

    public boolean generateAutoHeatingWire(int roomId, float maxLength) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;
        
        // Utiliser une commande pour rendre la génération annulable (undo/redo)
        ca.ulaval.glo2004.domain.commands.GenerateHeatingWireCommand command = 
            new ca.ulaval.glo2004.domain.commands.GenerateHeatingWireCommand(room, maxLength);
        commandHistory.executeCommand(command);
        
        // Retourner true si le fil a été généré (vérifier qu'il y a des intersections)
        return room.getHeatingWire() != null && 
               room.getHeatingWire().getListOfIntersections() != null && 
               !room.getHeatingWire().getListOfIntersections().isEmpty();
    }

    // ========== Gestion du fil chauffant (éditions manuelles) ==========

    // ========== Gestion du fil chauffant (éditions manuelles) ==========

    public boolean appendHeatingWireIntersection(int roomId, int intersectionId) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;
        return room.appendHeatingWireIntersectionBool(intersectionId);
    }

    public boolean truncateHeatingWireAt(int roomId, int intersectionId) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;
        return room.truncateHeatingWireAt(intersectionId);
    }

    public String getLastHeatingWireEditError(int roomId) {
        Room room = findRoom(roomId);
        if (room == null)
            return null;
        return room.getLastHeatingWireEditError();
    }

    // ========== Redimensionnement proportionnel des pièces irrégulières ==========

    /**
     * Redimensionne proportionnellement une pièce irrégulière
     * 
     * @param roomId ID de la pièce
     * @param scaleX Facteur d'échelle en X (1.0 = pas de changement)
     * @param scaleY Facteur d'échelle en Y (1.0 = pas de changement)
     * @return true si le redimensionnement a réussi
     */
    public boolean scaleIrregularRoom(int roomId, float scaleX, float scaleY) {
        Room room = findRoom(roomId);
        if (room == null || !room.isIrregular()) {
            return false;
        }

        // Calculer le centre du polygone comme point pivot
        float[] bounds = room.getPolygonBounds();
        float centerX = (bounds[0] + bounds[2]) / 2.0f; // (minX + maxX) / 2
        float centerY = (bounds[1] + bounds[3]) / 2.0f; // (minY + maxY) / 2
        Position pivotPoint = new Position(centerX, centerY);

        // Créer et exécuter la commande de redimensionnement
        ca.ulaval.glo2004.domain.commands.UpdateRoomScaleCommand command = new ca.ulaval.glo2004.domain.commands.UpdateRoomScaleCommand(
                room, scaleX, scaleY, pivotPoint);
        commandHistory.executeCommand(command);

        return true;
    }

    /**
     * Redimensionne une pièce irrégulière en fonction d'un point de départ et
     * d'arrivée
     * (utilisé pour le drag de redimensionnement)
     * 
     * @param roomId ID de la pièce
     * @param startX Position X initiale du curseur
     * @param startY Position Y initiale du curseur
     * @param endX   Position X finale du curseur
     * @param endY   Position Y finale du curseur
     * @param corner Coin utilisé pour le redimensionnement (0-3 ou -1 pour
     *               redimensionnement uniforme)
     * @return true si le redimensionnement a réussi
     */
    public boolean scaleIrregularRoomFromDrag(int roomId, float startX, float startY,
            float endX, float endY, int corner) {
        Room room = findRoom(roomId);
        if (room == null || !room.isIrregular()) {
            return false;
        }

        float[] bounds = room.getPolygonBounds();
        float minX = bounds[0];
        float minY = bounds[1];
        float maxX = bounds[2];
        float maxY = bounds[3];

        float deltaX = endX - startX;
        float deltaY = endY - startY;

        float currentWidth = maxX - minX;
        float currentHeight = maxY - minY;

        float scaleX = 1.0f;
        float scaleY = 1.0f;

        // ✅ CORRECTION : Calculer le facteur d'échelle selon le coin manipulé
        // IMPORTANT : Le point pivot change selon le coin !
        Position pivotPoint;

        switch (corner) {
            case 0: // Coin supérieur gauche (minX, maxY) - pivot = coin opposé (maxX, minY)
                pivotPoint = new Position(maxX, minY);
                if (currentWidth > 0)
                    scaleX = (currentWidth - deltaX) / currentWidth;
                if (currentHeight > 0)
                    scaleY = (currentHeight + deltaY) / currentHeight; // ✅ INVERSÉ
                break;
            case 1: // Coin supérieur droit (maxX, maxY) - pivot = coin opposé (minX, minY)
                pivotPoint = new Position(minX, minY);
                if (currentWidth > 0)
                    scaleX = (currentWidth + deltaX) / currentWidth;
                if (currentHeight > 0)
                    scaleY = (currentHeight + deltaY) / currentHeight; // ✅ INVERSÉ
                break;
            case 2: // Coin inférieur gauche (minX, minY) - pivot = coin opposé (maxX, maxY)
                pivotPoint = new Position(maxX, maxY);
                if (currentWidth > 0)
                    scaleX = (currentWidth - deltaX) / currentWidth;
                if (currentHeight > 0)
                    scaleY = (currentHeight - deltaY) / currentHeight; // ✅ INVERSÉ
                break;
            case 3: // Coin inférieur droit (maxX, minY) - pivot = coin opposé (minX, maxY)
                pivotPoint = new Position(minX, maxY);
                if (currentWidth > 0)
                    scaleX = (currentWidth + deltaX) / currentWidth;
                if (currentHeight > 0)
                    scaleY = (currentHeight - deltaY) / currentHeight; // ✅ INVERSÉ
                break;
            default: // Redimensionnement uniforme (proportionnel)
                // Centre comme pivot
                float centerX = (minX + maxX) / 2.0f;
                float centerY = (minY + maxY) / 2.0f;
                pivotPoint = new Position(centerX, centerY);
                float avgDelta = (Math.abs(deltaX) + Math.abs(deltaY)) / 2.0f;
                float avgDim = (currentWidth + currentHeight) / 2.0f;
                if (avgDim > 0) {
                    float scale = 1.0f + avgDelta / avgDim;
                    scaleX = scale;
                    scaleY = scale;
                }
                break;
        }

        // Limiter l'échelle pour éviter les dimensions trop petites ou négatives
        scaleX = Math.max(0.1f, Math.min(10.0f, scaleX));
        scaleY = Math.max(0.1f, Math.min(10.0f, scaleY));

        // ✅ UTILISER LE PIVOT POINT CALCULÉ
        ca.ulaval.glo2004.domain.commands.UpdateRoomScaleCommand command = new ca.ulaval.glo2004.domain.commands.UpdateRoomScaleCommand(
                room, scaleX, scaleY, pivotPoint);
        commandHistory.executeCommand(command);

        room.normalizePolygonToOrigin();

        return true;
    }

    /**
     * Déplace une pièce irrégulière en appliquant une translation
     */
    public void translateIrregularRoom(int roomId, float deltaX, float deltaY) {
        Room room = findRoom(roomId);
        if (room == null || !room.isIrregular()) {
            return;
        }

        // Déplacer tous les points du polygone
        for (Position point : room.getPolygonPoints()) {
            point.setX(point.getX() + deltaX);
            point.setY(point.getY() + deltaY);
        }

        // Déplacer tous les meubles
        for (Furniture furniture : room.getFurnitureList()) {
            Position pos = furniture.getPosition();
            pos.setX(pos.getX() + deltaX);
            pos.setY(pos.getY() + deltaY);
        }

        // Déplacer tous les éléments chauffants
        for (HeatingElement element : room.getHeatingElementsList()) {
            Position pos = element.getPosition();
            pos.setX(pos.getX() + deltaX);
            pos.setY(pos.getY() + deltaY);
        }

        // Déplacer tous les thermostats
        for (Thermostat thermostat : room.getThermostatsList()) {
            Position pos = thermostat.getPosition();
            pos.setX(pos.getX() + deltaX);
            pos.setY(pos.getY() + deltaY);
        }

        // Déplacer la membrane si elle existe
        if (room.getMembrane() != null && room.getMembrane().getDimensions() != null) {
            for (Intersection inter : room.getMembrane().getDimensions()) {
                if (inter != null && inter.getPosition() != null) {
                    Position pos = inter.getPosition();
                    pos.setX(pos.getX() + deltaX);
                    pos.setY(pos.getY() + deltaY);
                }
            }
        }
    }

    /**
     * Normalise la position d'une pièce irrégulière (remet le coin en bas à gauche
     * à 0,0)
     */
    public void normalizeIrregularRoomPosition(int roomId) {
        Room room = findRoom(roomId);
        if (room == null || !room.isIrregular()) {
            return;
        }

        room.normalizePolygonToOrigin();
    }

    public boolean regenerateHeatingWireFromDrag(int roomId,
            int anchorIntersectionId,
            int targetIntersectionId) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;

        return room.regenerateHeatingWireFromDrag(anchorIntersectionId, targetIntersectionId);
    }

    public boolean regenerateHeatingWireFromTurn(int roomId, int anchorIntersectionId, Room.Direction dir) {
        Room room = findRoom(roomId);
        if (room == null)
            return false;
        return room.regenerateHeatingWireFromTurn(anchorIntersectionId, dir);
    }

    public boolean continueAutoHeatingWireFromLastWithRollback(int roomId) {
        Room r = findRoom(roomId);
        if (r == null)
            return false;
        return r.continueAutoHeatingWireFromLastWithRollback();
    }

    /**
     * Met à jour la direction du fil chauffant à partir d'une intersection donnée.
     * Utilise le système de commandes pour permettre undo/redo.
     * 
     * @param roomId ID de la pièce
     * @param anchorIntersectionId ID de l'intersection sur le fil existant (point d'ancrage)
     * @param targetIntersectionId ID de l'intersection adjacente (nouvelle direction)
     * @return true si la mise à jour a réussi, false sinon
     */
    public boolean updateHeatingWireDirection(int roomId, int anchorIntersectionId, int targetIntersectionId) {
        System.out.println("[DEBUG Controller] updateHeatingWireDirection appelé : roomId=" + roomId + ", anchor=" + anchorIntersectionId + ", target=" + targetIntersectionId);
        Room room = findRoom(roomId);
        if (room == null) {
            System.out.println("[DEBUG Controller] Room non trouvée!");
            return false;
        }
        System.out.println("[DEBUG Controller] Room trouvée, création de la commande");
        
        ca.ulaval.glo2004.domain.commands.UpdateHeatingWireDirectionCommand command = 
            new ca.ulaval.glo2004.domain.commands.UpdateHeatingWireDirectionCommand(
                room, anchorIntersectionId, targetIntersectionId);
        
        System.out.println("[DEBUG Controller] Exécution de la commande");
        commandHistory.executeCommand(command);
        System.out.println("[DEBUG Controller] Commande exécutée");
        return true;
    }

}
