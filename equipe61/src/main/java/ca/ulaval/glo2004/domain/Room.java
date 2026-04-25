package ca.ulaval.glo2004.domain;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.FurnitureType;
import ca.ulaval.glo2004.utils.Position;

public class Room {
    private int id;
    private List<Position> dimensions;
    private List<Furniture> furnitures = new ArrayList<>();
    private List<DiversElement> elements = new ArrayList<>();
    private List<HeatingElement> heatingElements = new ArrayList<>();
    private List<Thermostat> thermostats = new ArrayList<>();
    private Membrane membrane;
    private HeatingWire heatingWire;
    private boolean manualWireEditMode = false;

    private boolean isIrregular = false;
    private List<Position> polygonPoints = new ArrayList<>();

    // Contraintes (en pouces)
    private static final float MIN_DIST_TO_HEATING_ELEMENT = 8f;
    private static final float MIN_DIST_TO_DRAIN          = 6f;
    private static final float MIN_DIST_TO_TOILET_DRAIN   = 10f;
    private static final float MIN_DIST_TO_WALL_OR_FURN   = 3f;

    public enum Direction { UP, DOWN, LEFT, RIGHT }

    // 10 pieds = 120 pouces
    private static final float MAX_STRAIGHT_RUN_INCHES    = 120f;

    public int getId() { return id; }
    public List<Position> getDimension() { return dimensions; }
    public List<Furniture> getFurnitureList() { return furnitures; }
    public List<DiversElement> getMiscElementsList() { return elements; }
    public List<HeatingElement> getHeatingElementsList() { return heatingElements; }
    
    /**
     * Récupère un élément chauffant par son ID
     */
    public HeatingElement getHeatingElementById(int heatingElementId) {
        for (HeatingElement element : heatingElements) {
            if (element.getId() == heatingElementId) {
                return element;
            }
        }
        return null;
    }
    public List<Thermostat> getThermostatsList() { return thermostats; }

    public void setId(int id) { this.id = id; }
    public void setDimensions(List<Position> dimensions) { this.dimensions = dimensions; }
    
    public boolean isIrregular() { return isIrregular; }
    public void setIrregular(boolean irregular) { this.isIrregular = irregular; }
    
    public List<Position> getPolygonPoints() { return polygonPoints; }
    public void setPolygonPoints(List<Position> points) { this.polygonPoints = points; }
    
    /**
     * Ajoute un point au polygone de la pièce irrégulière
     */
    public void addPolygonPoint(Position point) {
        polygonPoints.add(point);
    }
    
    /**
     * Supprime un point du polygone à l'index donné
     */
    public boolean removePolygonPoint(int index) {
        if (index >= 0 && index < polygonPoints.size()) {
            polygonPoints.remove(index);
            return true;
        }
        return false;
    }
    
    /**
     * Modifie la position d'un point du polygone
     */
    public boolean updatePolygonPoint(int index, Position newPosition) {
        if (index >= 0 && index < polygonPoints.size()) {
            polygonPoints.set(index, newPosition);
            return true;
        }
        return false;
    }
    
    /**
     * Vérifie si le polygone est valide (au moins 3 points)
     */
    public boolean isValidPolygon() {
        return polygonPoints.size() >= 3;
    }
    
    /**
     * Calcule les limites du polygone (min/max x et y)
     */
    public float[] getPolygonBounds() {
        if (polygonPoints.isEmpty()) {
            return new float[]{0, 0, 0, 0}; // minX, minY, maxX, maxY
        }
        
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = Float.MIN_VALUE;
        float maxY = Float.MIN_VALUE;
        
        for (Position p : polygonPoints) {
            minX = Math.min(minX, p.getX());
            minY = Math.min(minY, p.getY());
            maxX = Math.max(maxX, p.getX());
            maxY = Math.max(maxY, p.getY());
        }
        
        return new float[]{minX, minY, maxX, maxY};
    }
    
    /**
     * Normalise le polygone et tous les objets dans la pièce pour que le coin inférieur gauche
     * de la boîte englobante soit à (0, 0)
     * Ne fait rien si le polygone a moins de 3 points (pas encore un polygone valide)
     */
    public void normalizePolygonToOrigin() {
        if (polygonPoints.isEmpty() || polygonPoints.size() < 3) {
            return;
        }
        
        float[] bounds = getPolygonBounds();
        float offsetX = bounds[0]; // minX
        float offsetY = bounds[1]; // minY
        
        // Translater tous les points du polygone
        for (Position p : polygonPoints) {
            p.setX(p.getX() - offsetX);
            p.setY(p.getY() - offsetY);
        }
        
        // Translater tous les meubles
        for (Furniture f : furnitures) {
            Position pos = f.getPosition();
            pos.setX(pos.getX() - offsetX);
            pos.setY(pos.getY() - offsetY);
        }
        
        // Translater tous les éléments chauffants
        for (HeatingElement he : heatingElements) {
            Position pos = he.getPosition();
            pos.setX(pos.getX() - offsetX);
            pos.setY(pos.getY() - offsetY);
        }
        
        // Translater tous les thermostats
        for (Thermostat t : thermostats) {
            Position pos = t.getPosition();
            pos.setX(pos.getX() - offsetX);
            pos.setY(pos.getY() - offsetY);
        }
        
        // Si la membrane existe, la translater aussi
        if (membrane != null && membrane.getDimensions() != null) {
            for (Intersection inter : membrane.getDimensions()) {
                if (inter != null && inter.getPosition() != null) {
                    Position pos = inter.getPosition();
                    pos.setX(pos.getX() - offsetX);
                    pos.setY(pos.getY() - offsetY);
                }
            }
        }
    }
    
    /**
     * Teste si un point est à l'intérieur du polygone (Ray casting algorithm)
     */
    public boolean isPointInsidePolygon(float x, float y) {
        if (!isIrregular || polygonPoints.size() < 3) {
            return false;
        }
        
        int intersections = 0;
        int n = polygonPoints.size();
        
        for (int i = 0; i < n; i++) {
            Position p1 = polygonPoints.get(i);
            Position p2 = polygonPoints.get((i + 1) % n);
            
            if (((p1.getY() > y) != (p2.getY() > y)) &&
                (x < (p2.getX() - p1.getX()) * (y - p1.getY()) / (p2.getY() - p1.getY()) + p1.getX())) {
                intersections++;
            }
        }
        
        return (intersections % 2) == 1;
    }
    
    /**
     * Classe représentant un segment de mur avec sa position optimale pour un élément chauffant
     */
    public static class WallSegment {
        public Position point1;
        public Position point2;
        public Position optimalPosition; // Position optimale (centrée) sur le mur
        public float distance; // Distance du point cliqué au mur
        public float wallLength;
        public float rotation; // Angle de rotation en degrés pour aligner avec le mur
        
        public WallSegment(Position p1, Position p2, Position optimal, float dist, float length, float rot) {
            this.point1 = p1;
            this.point2 = p2;
            this.optimalPosition = optimal;
            this.distance = dist;
            this.wallLength = length;
            this.rotation = rot;
        }
    }
    
    /**
     * Trouve le mur le plus proche d'un point donné dans une pièce irrégulière
     * et calcule la position optimale pour placer un élément chauffant
     * 
     * @param clickX Position X du point (centre approximatif de l'élément)
     * @param clickY Position Y du point
     * @param elementWidth Largeur de l'élément chauffant
     * @param elementDepth Profondeur de l'élément chauffant
     * @return WallSegment contenant les infos du mur le plus proche et la position optimale
     */
    public WallSegment findClosestWallAndPosition(float clickX, float clickY, 
                                                   float elementWidth, float elementDepth) {
        if (!isIrregular || polygonPoints.size() < 2) {
            return null;
        }
        
        WallSegment closestWall = null;
        float minDistance = Float.MAX_VALUE;
        int n = polygonPoints.size();
        
        // Parcourir tous les murs pour trouver le plus proche
        for (int i = 0; i < n; i++) {
            Position p1 = polygonPoints.get(i);
            Position p2 = polygonPoints.get((i + 1) % n);
            
            // Calculer le point le plus proche sur ce segment
            PointOnSegment closest = closestPointOnSegment(clickX, clickY, p1, p2);
            
            if (closest.distance < minDistance) {
                minDistance = closest.distance;
                
                // Calculer la longueur du mur
                float wallLength = distanceBetweenPoints(p1, p2);
                
                // Calculer l'angle du mur (en degrés)
                float wallAngle = calculateWallAngle(p1, p2);
                
                // Calculer la position optimale pour l'élément chauffant
                Position optimalPos = calculateOptimalHeatingPosition(
                    p1, p2, elementWidth, elementDepth, wallLength, wallAngle
                );
                
                closestWall = new WallSegment(p1, p2, optimalPos, closest.distance, wallLength, wallAngle);
            }
        }
        
        return closestWall;
    }
    
    /**
     * Calcule l'angle d'un mur en degrés
     */
    private float calculateWallAngle(Position p1, Position p2) {
        float dx = p2.getX() - p1.getX();
        float dy = p2.getY() - p1.getY();
        return (float) Math.toDegrees(Math.atan2(dy, dx));
    }
    
    /**
     * Calcule la position le long d'un mur donné en fonction de la position de la souris
     * L'élément reste collé au mur mais se déplace le long de celui-ci
     */
    public Position calculatePositionAlongWall(WallSegment wall, float mouseX, float mouseY,
                                               float elementWidth, float elementDepth) {
        if (wall == null) return null;
        
        Position p1 = wall.point1;
        Position p2 = wall.point2;
        
        float x1 = p1.getX();
        float y1 = p1.getY();
        float x2 = p2.getX();
        float y2 = p2.getY();
        
        // Vecteur du mur
        float wallDx = x2 - x1;
        float wallDy = y2 - y1;
        float wallLen = (float) Math.sqrt(wallDx * wallDx + wallDy * wallDy);
        float wallDirX = wallDx / wallLen;
        float wallDirY = wallDy / wallLen;
        
        // Projeter la position de la souris sur le mur
        float mouseToP1_X = mouseX - x1;
        float mouseToP1_Y = mouseY - y1;
        
        // Projection scalaire sur le mur
        float projection = mouseToP1_X * wallDirX + mouseToP1_Y * wallDirY;
        
        // Clamper pour rester sur le mur, en tenant compte de la largeur de l'élément
        float minProjection = elementWidth / 2;
        float maxProjection = wallLen - elementWidth / 2;
        projection = Math.max(minProjection, Math.min(maxProjection, projection));
        
        // Position centrée sur le mur
        float centerOnWallX = x1 + wallDirX * projection;
        float centerOnWallY = y1 + wallDirY * projection;
        
        // Décaler pour obtenir le coin de l'élément (centré - largeur/2)
        float offsetAlongWall = projection - elementWidth / 2;
        offsetAlongWall = Math.max(0, Math.min(wallLen - elementWidth, offsetAlongWall));
        
        float wallPointX = x1 + wallDirX * offsetAlongWall;
        float wallPointY = y1 + wallDirY * offsetAlongWall;
        
        // Normale vers l'intérieur
        float normalX = -wallDirY;
        float normalY = wallDirX;
        
        float midX = (x1 + x2) / 2;
        float midY = (y1 + y2) / 2;
        float testX = midX + normalX * 5;
        float testY = midY + normalY * 5;
        
        if (!isPointInsidePolygon(testX, testY)) {
            normalX = -normalX;
            normalY = -normalY;
        }
        
        // Décaler vers l'intérieur
        float posX = wallPointX + normalX * elementDepth;
        float posY = wallPointY + normalY * elementDepth;
        
        return new Position(posX, posY);
    }

    /**
     * Met à jour les éléments chauffants qui sont sur un mur donné
     * À appeler quand un point du polygone est déplacé
     * 
     * @param pointIndex Index du point qui a été modifié
     */
    public void updateHeatingElementsOnWall(int pointIndex) {
        if (!isIrregular || polygonPoints.size() < 3) return;
        
        int n = polygonPoints.size();
        
        // Un point modifié affecte 2 murs : celui qui commence à ce point et celui qui finit à ce point
        int[] affectedWalls = {
            (pointIndex - 1 + n) % n,  // Mur qui finit au point modifié
            pointIndex                  // Mur qui commence au point modifié
        };
        
        for (int wallIndex : affectedWalls) {
            Position p1 = polygonPoints.get(wallIndex);
            Position p2 = polygonPoints.get((wallIndex + 1) % n);
            
            // Pour chaque élément chauffant
            for (HeatingElement element : heatingElements) {
                // Vérifier si l'élément est proche de ce mur
                Position elemPos = element.getPosition();
                Dimension elemDim = element.getDimension();
                
                // Trouver le mur actuel de l'élément
                WallSegment currentWall = findClosestWallAndPosition(
                    elemPos.getX() + elemDim.getWidth() / 2,
                    elemPos.getY() + elemDim.getLenght() / 2,
                    elemDim.getWidth(),
                    elemDim.getLenght()
                );
                
                if (currentWall == null) continue;
                
                // Vérifier si c'est le même mur (comparer les points)
                boolean sameWall = 
                    (Math.abs(currentWall.point1.getX() - p1.getX()) < 1 &&
                     Math.abs(currentWall.point1.getY() - p1.getY()) < 1 &&
                     Math.abs(currentWall.point2.getX() - p2.getX()) < 1 &&
                     Math.abs(currentWall.point2.getY() - p2.getY()) < 1);
                
                if (sameWall) {
                    // Recalculer la position de l'élément sur le nouveau mur
                    float wallLength = distanceBetweenPoints(p1, p2);
                    float wallAngle = calculateWallAngle(p1, p2);
                    
                    // Calculer la nouvelle position (centrée sur le mur)
                    Position newPos = calculateOptimalHeatingPosition(
                        p1, p2, 
                        elemDim.getWidth(), 
                        elemDim.getLenght(), 
                        wallLength, 
                        wallAngle
                    );
                    
                    // Mettre à jour l'élément
                    element.setPosition(newPos);
                    element.setRotation(wallAngle);
                }
            }
        }
    }

    /**
     * Vérifie si un point du polygone peut être déplacé vers une nouvelle position
     * sans causer de problèmes avec les éléments chauffants
     * 
     * @param pointIndex Index du point à déplacer
     * @param newX Nouvelle position X
     * @param newY Nouvelle position Y
     * @return true si le déplacement est autorisé
     */
    public boolean canMovePolygonPoint(int pointIndex, float newX, float newY) {
        // if (!isIrregular || polygonPoints.size() < 3) return true;
        
        // // Sauvegarder l'ancienne position
        // Position oldPos = polygonPoints.get(pointIndex);
        // float oldX = oldPos.getX();
        // float oldY = oldPos.getY();
        
        // // Appliquer temporairement le changement
        // oldPos.setX(newX);
        // oldPos.setY(newY);
        
        // // Vérifier que tous les 4 coins de chaque élément chauffant restent dans la pièce
        // boolean allValid = true;
        
        // for (HeatingElement element : heatingElements) {
        //     Position elemPos = element.getPosition();
        //     Dimension elemDim = element.getDimension();
        //     float rotation = element.getRotation();
            
        //     // Calculer les 4 coins de l'élément avec rotation
        //     double angleRad = Math.toRadians(rotation);
            
        //     float corner1X = elemPos.getX();
        //     float corner1Y = elemPos.getY();
            
        //     float corner2X = (float)(elemPos.getX() + elemDim.getWidth() * Math.cos(angleRad));
        //     float corner2Y = (float)(elemPos.getY() + elemDim.getWidth() * Math.sin(angleRad));
            
        //     float corner3X = (float)(elemPos.getX() + elemDim.getWidth() * Math.cos(angleRad));
        //     float corner3Y = (float)(elemPos.getY() + elemDim.getWidth() * Math.sin(angleRad));
            
        //     float corner4X = (float)(elemPos.getX() - elemDim.getLenght() * Math.sin(angleRad));
        //     float corner4Y = (float)(elemPos.getY() + elemDim.getLenght() * Math.cos(angleRad));
            
        //     // Vérifier que les 4 coins sont dans la pièce
        //     if (!isPointInsidePolygon(corner1X, corner1Y) ||
        //         !isPointInsidePolygon(corner2X, corner2Y) ||
        //         !isPointInsidePolygon(corner3X, corner3Y) ||
        //         !isPointInsidePolygon(corner4X, corner4Y)) {
        //         allValid = false;
        //         break;
        //     }
        // }
        
        // // Restaurer l'ancienne position
        // oldPos.setX(oldX);
        // oldPos.setY(oldY);
        
        // return allValid;
        return true;
    }
    
    /**
     * Classe pour stocker un point sur un segment avec sa distance
     */
    private static class PointOnSegment {
        public float x;
        public float y;
        public float distance;
        
        public PointOnSegment(float x, float y, float distance) {
            this.x = x;
            this.y = y;
            this.distance = distance;
        }
    }
    
    /**
     * Trouve le point le plus proche sur un segment de ligne
     * 
     * @param px Point X à tester
     * @param py Point Y à tester
     * @param p1 Premier point du segment
     * @param p2 Deuxième point du segment
     * @return Le point le plus proche sur le segment avec sa distance
     */
    private PointOnSegment closestPointOnSegment(float px, float py, Position p1, Position p2) {
        float x1 = p1.getX();
        float y1 = p1.getY();
        float x2 = p2.getX();
        float y2 = p2.getY();
        
        float dx = x2 - x1;
        float dy = y2 - y1;
        
        // Si le segment est un point
        if (dx == 0 && dy == 0) {
            float dist = distance(px, py, x1, y1);
            return new PointOnSegment(x1, y1, dist);
        }
        
        // Calculer le paramètre t (projection du point sur la ligne)
        float t = ((px - x1) * dx + (py - y1) * dy) / (dx * dx + dy * dy);
        
        // Clamper t entre 0 et 1 pour rester sur le segment
        t = Math.max(0, Math.min(1, t));
        
        // Calculer le point le plus proche
        float closestX = x1 + t * dx;
        float closestY = y1 + t * dy;
        
        float dist = distance(px, py, closestX, closestY);
        
        return new PointOnSegment(closestX, closestY, dist);
    }
    
    /**
     * Calcule la position optimale pour placer un élément chauffant sur le premier mur (1-2)
     * L'élément sera centré sur le mur et pivoté pour suivre l'angle du mur
     * 
     * @param p1 Point 1 du mur
     * @param p2 Point 2 du mur
     * @param elementWidth Largeur de l'élément
     * @param elementDepth Profondeur de l'élément
     * @param wallLength Longueur du mur
     * @param wallAngle Angle du mur en degrés
     * @return Position optimale (coin intérieur de l'élément, côté pièce)
     */
    public Position calculateOptimalHeatingPosition(Position p1, Position p2, 
                                                     float elementWidth, float elementDepth,
                                                     float wallLength, float wallAngle) {
        float x1 = p1.getX();
        float y1 = p1.getY();
        float x2 = p2.getX();
        float y2 = p2.getY();
        
        // Vecteur du mur (de p1 vers p2)
        float wallDx = x2 - x1;
        float wallDy = y2 - y1;
        
        // Normaliser le vecteur du mur
        float wallLen = (float) Math.sqrt(wallDx * wallDx + wallDy * wallDy);
        float wallDirX = wallDx / wallLen;
        float wallDirY = wallDy / wallLen;
        
        // Normale perpendiculaire (rotation de 90° vers la gauche)
        float normalX = -wallDirY;
        float normalY = wallDirX;
        
        // Vérifier si la normale pointe vers l'intérieur
        float midX = (x1 + x2) / 2;
        float midY = (y1 + y2) / 2;
        float testX = midX + normalX * 5;
        float testY = midY + normalY * 5;
        
        if (!isPointInsidePolygon(testX, testY)) {
            normalX = -normalX;
            normalY = -normalY;
        }
        
        // Centrer l'élément sur le mur (position le long du mur)
        float offsetAlongWall = Math.max(0, (wallLength - elementWidth) / 2);
        
        // Point sur le mur (bord qui touche le mur)
        float wallPointX = x1 + wallDirX * offsetAlongWall;
        float wallPointY = y1 + wallDirY * offsetAlongWall;
        
        // Décaler vers l'intérieur de la profondeur de l'élément
        // Ceci donne le coin intérieur de l'élément
        float posX = wallPointX + normalX * elementDepth;
        float posY = wallPointY + normalY * elementDepth;
        
        return new Position(posX, posY);
    }
    
    /**
     * Calcule la distance euclidienne entre deux points
     */
    private float distance(float x1, float y1, float x2, float y2) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }
    
    /**
     * Calcule la distance entre deux positions
     */
    private float distanceBetweenPoints(Position p1, Position p2) {
        return distance(p1.getX(), p1.getY(), p2.getX(), p2.getY());
    }
    
    /**
     * Retourne le nombre de murs de la pièce
     * Pour une pièce rectangulaire: 4 murs (Top=0, Right=1, Bottom=2, Left=3)
     * Pour une pièce irrégulière: nombre de segments du polygone
     */
    public int getWallCount() {
        if (isIrregular) {
            return polygonPoints.size();
        } else {
            return 4; // Rectangulaire: 4 murs
        }
    }
    
    /**
     * Retourne le nom du mur pour l'affichage
     */
    public String getWallName(int wallId) {
        if (!isIrregular) {
            // Pièce rectangulaire - Système monde: (0,0) en bas à gauche
            switch (wallId) {
                case 0: return "Bas (Bottom)";      // Y=0
                case 1: return "Droite (Right)";
                case 2: return "Haut (Top)";        // Y=max
                case 3: return "Gauche (Left)";     // X=0
                default: return "Mur inconnu";
            }
        } else {
            // Pièce irrégulière
            return "Mur " + (wallId + 1) + " (point " + (wallId + 1) + " → " + ((wallId + 1) % polygonPoints.size() + 1) + ")";
        }
    }
    
    /**
     * Détecte automatiquement le mur le plus proche d'un élément
     * Retourne l'ID du mur (0=Haut, 1=Droite, 2=Bas, 3=Gauche)
     */
    public int detectWallFromPosition(float posX, float posY, float elementWidth, float elementDepth) {
        if (isIrregular) {
            // Pour l'instant, pas de détection pour pièces irrégulières
            return -1;
        }
    
        if (dimensions == null || dimensions.isEmpty()) {
            return -1;
        }

        float roomWidth = dimensions.get(0).getX();
        float roomHeight = dimensions.get(0).getY();
        float tolerance = 2.0f; // Tolérance de 2 pouces

        // Calculer les bords de l'élément (bounding box)
        float left = posX;
        float right = posX + elementWidth;
        float top = posY;
        float bottom = posY + elementDepth;
        
        // Vérifier chaque mur dans l'ordre de priorité
        // Mur 0 (Haut) - bord supérieur proche de Y=0
        if (Math.abs(top) < tolerance) {
            return 0;
        }
        
        // Mur 1 (Droite) - bord droit proche de X=roomWidth
        if (Math.abs(right - roomWidth) < tolerance) {
            return 1;
        }
        
        // Mur 2 (Bas) - bord inférieur proche de Y=roomHeight
        if (Math.abs(bottom - roomHeight) < tolerance) {
            return 2;
        }
        
        // Mur 3 (Gauche) - bord gauche proche de X=0
        if (Math.abs(left) < tolerance) {
            return 3;
        }
        
        // Aucun mur détecté
        return -1;
    }
    
    /**
     * Trouve la position la plus proche sur le mur le plus proche pour un élément
     * Retourne [x, y, rotation, wallId]
     */
    public float[] snapToNearestWall(float posX, float posY, float elementWidth, float elementDepth) {
        if (!isIrregular || polygonPoints.size() < 3) {
            // Pour pièces régulières ou polygones invalides, retourner position d'origine
            return new float[]{posX, posY, 0, -1, 0};
        }
        
        float minDistance = Float.MAX_VALUE;
        float bestX = posX;
        float bestY = posY;
        float bestRotation = 0;
        int bestWallId = -1;
        float bestDistanceOnWall = 0;
        
        // Parcourir tous les murs du polygone
        for (int i = 0; i < polygonPoints.size(); i++) {
            Position p1 = polygonPoints.get(i);
            Position p2 = polygonPoints.get((i + 1) % polygonPoints.size());
            
            float x1 = p1.getX();
            float y1 = p1.getY();
            float x2 = p2.getX();
            float y2 = p2.getY();
            
            // Calculer le point le plus proche sur ce segment de mur
            float[] closestPoint = closestPointOnSegment(posX, posY, x1, y1, x2, y2);
            float closestX = closestPoint[0];
            float closestY = closestPoint[1];
            
            // Distance au point le plus proche sur ce mur
            float dx = posX - closestX;
            float dy = posY - closestY;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            
            if (distance < minDistance) {
                // Calculer l'angle du mur
                float wallAngle = (float) Math.toDegrees(Math.atan2(y2 - y1, x2 - x1));
                
                // Calculer le vecteur normal (perpendiculaire vers l'intérieur)
                float wallDx = x2 - x1;
                float wallDy = y2 - y1;
                float wallLen = (float) Math.sqrt(wallDx * wallDx + wallDy * wallDy);
                float normalX = -wallDy / wallLen; // Perpendiculaire
                float normalY = wallDx / wallLen;
                
                // Vérifier si le centre de la pièce est dans cette direction
                float centerX = 0, centerY = 0;
                for (Position p : polygonPoints) {
                    centerX += p.getX();
                    centerY += p.getY();
                }
                centerX /= polygonPoints.size();
                centerY /= polygonPoints.size();
                
                float toCenterX = centerX - closestX;
                float toCenterY = centerY - closestY;
                float dot = normalX * toCenterX + normalY * toCenterY;
                
                // Inverser la normale si elle pointe vers l'extérieur
                if (dot < 0) {
                    normalX = -normalX;
                    normalY = -normalY;
                }
                
                // Calculer la distance le long du mur depuis p1
                float distanceAlongWall = (float) Math.sqrt(
                    (closestX - x1) * (closestX - x1) + 
                    (closestY - y1) * (closestY - y1)
                );
                
                // Décaler l'élément vers l'intérieur pour que le rebord soit contre le mur
                float finalX = closestX + normalX * elementDepth;
                float finalY = closestY + normalY * elementDepth;
                
                minDistance = distance;
                bestX = finalX;
                bestY = finalY;
                bestRotation = wallAngle;
                bestWallId = i;
                bestDistanceOnWall = distanceAlongWall;
            }
        }
        
        return new float[]{bestX, bestY, bestRotation, bestWallId, bestDistanceOnWall};
    }
    
    /**
     * Trouve le point le plus proche sur un segment de ligne
     */
    private float[] closestPointOnSegment(float px, float py, float x1, float y1, float x2, float y2) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        
        if (dx == 0 && dy == 0) {
            // Le segment est un point
            return new float[]{x1, y1};
        }
        
        // Paramètre t du point le plus proche sur la ligne
        float t = ((px - x1) * dx + (py - y1) * dy) / (dx * dx + dy * dy);
        
        // Limiter t entre 0 et 1 pour rester sur le segment
        t = Math.max(0, Math.min(1, t));
        
        float closestX = x1 + t * dx;
        float closestY = y1 + t * dy;
        
        return new float[]{closestX, closestY};
    }
    
    /**
     * Calcule la longueur d'un mur
     */
    public float getWallLength(int wallId) {
        if (!isIrregular) {
            // Pièce rectangulaire
            if (dimensions == null || dimensions.isEmpty()) return 0;
            
            float width = dimensions.get(0).getX();
            float height = dimensions.get(0).getY();
            
            switch (wallId) {
                case 0: // Top
                case 2: // Bottom
                    return width;
                case 1: // Right
                case 3: // Left
                    return height;
                default:
                    return 0;
            }
        } else {
            // Pièce irrégulière
            if (wallId < 0 || wallId >= polygonPoints.size()) return 0;
            
            Position p1 = polygonPoints.get(wallId);
            Position p2 = polygonPoints.get((wallId + 1) % polygonPoints.size());
            
            return distanceBetweenPoints(p1, p2);
        }
    }
    
    /**
     * Modifie la longueur d'un mur en déplaçant le point suivant
     * @param wallId ID du mur (segment du point wallId au point wallId+1)
     * @param newLength Nouvelle longueur souhaitée en pouces
     * @return true si la modification a réussi
     */
    public boolean updateWallLength(int wallId, float newLength) {
        if (!isIrregular || wallId < 0 || wallId >= polygonPoints.size() || newLength <= 0) {
            return false;
        }
        
        Position p1 = polygonPoints.get(wallId);
        int nextIndex = (wallId + 1) % polygonPoints.size();
        Position p2 = polygonPoints.get(nextIndex);
        
        // Calculer la direction du mur
        float dx = p2.getX() - p1.getX();
        float dy = p2.getY() - p1.getY();
        float currentLength = (float) Math.sqrt(dx * dx + dy * dy);
        
        if (currentLength < 0.01f) {
            return false; // Mur dégénéré
        }
        
        // Normaliser la direction
        float dirX = dx / currentLength;
        float dirY = dy / currentLength;
        
        // Calculer la nouvelle position du point p2
        float newX = p1.getX() + dirX * newLength;
        float newY = p1.getY() + dirY * newLength;
        
        // Mettre à jour la position
        p2.setX(newX);
        p2.setY(newY);
        
        // Régénérer automatiquement le fil chauffant si nécessaire
        autoRegenerateHeatingWireIfPossible();
        
        return true;
    }
    
    /**
     * Calcule la position et rotation d'un élément chauffant sur un mur spécifique
     * @param wallId ID du mur (0-3 pour rectangulaire, 0-N pour irrégulière)
     * @param distanceOnWall Distance depuis le début du mur (en pouces)
     * @param elementWidth Largeur de l'élément
     * @param elementDepth Profondeur de l'élément
     * @return Position et rotation [x, y, rotation]
     */
    public float[] calculatePositionOnWall(int wallId, float distanceOnWall, float elementWidth, float elementDepth) {
        if (!isIrregular) {
            return calculatePositionOnRectangularWall(wallId, distanceOnWall, elementWidth, elementDepth);
        } else {
            return calculatePositionOnIrregularWall(wallId, distanceOnWall, elementWidth, elementDepth);
        }
    }
    
    /**
     * Calcule la position sur un mur rectangulaire
     */
    private float[] calculatePositionOnRectangularWall(int wallId, float distanceOnWall, float elementWidth, float elementDepth) {
        if (dimensions == null || dimensions.isEmpty()) {
            return new float[]{0, 0, 0};
        }
        
        float roomWidth = dimensions.get(0).getX();
        float roomHeight = dimensions.get(0).getY();
        
        float x = 0, y = 0, rotation = 0;
        
        switch (wallId) {
            case 0: // Mur du HAUT (Top) - Y=0
                x = distanceOnWall;
                y = 0;
                rotation = 0;
                break;
                
            case 1: // Mur de droite (Right)
                x = roomWidth - elementDepth;
                y = distanceOnWall;
                rotation = 90;
                break;
                
            case 2: // Mur du BAS (Bottom) - Y=max
                x = distanceOnWall;
                y = roomHeight - elementDepth;
                rotation = 180;
                break;
                
            case 3: // Mur de gauche (Left)
                x = 0;
                y = distanceOnWall;
                rotation = 270;
                break;
        }
        
        return new float[]{x, y, rotation};
    }
    
    /**
     * Calcule la position sur un mur irrégulier
     */
    private float[] calculatePositionOnIrregularWall(int wallId, float distanceOnWall, float elementWidth, float elementDepth) {
        if (wallId < 0 || wallId >= polygonPoints.size()) {
            return new float[]{0, 0, 0};
        }
        
        Position p1 = polygonPoints.get(wallId);
        Position p2 = polygonPoints.get((wallId + 1) % polygonPoints.size());
        
        float x1 = p1.getX();
        float y1 = p1.getY();
        float x2 = p2.getX();
        float y2 = p2.getY();
        
        // Vecteur du mur
        float wallDx = x2 - x1;
        float wallDy = y2 - y1;
        float wallLen = (float) Math.sqrt(wallDx * wallDx + wallDy * wallDy);
        float wallDirX = wallDx / wallLen;
        float wallDirY = wallDy / wallLen;
        
        // Angle du mur
        float wallAngle = (float) Math.toDegrees(Math.atan2(wallDy, wallDx));
        
        // Normale vers l'intérieur
        float normalX = -wallDirY;
        float normalY = wallDirX;
        
        // Vérifier si la normale pointe vers l'intérieur
        float midX = (x1 + x2) / 2;
        float midY = (y1 + y2) / 2;
        float testX = midX + normalX * 5;
        float testY = midY + normalY * 5;
        
        if (!isPointInsidePolygon(testX, testY)) {
            normalX = -normalX;
            normalY = -normalY;
        }
        
        // Point sur le mur à la distance spécifiée
        float wallPointX = x1 + wallDirX * distanceOnWall;
        float wallPointY = y1 + wallDirY * distanceOnWall;
        
        // Décaler l'élément vers l'intérieur de elementDepth
        // pour que le rebord extérieur soit contre le mur
        float posX = wallPointX + normalX * elementDepth;
        float posY = wallPointY + normalY * elementDepth;
        
        return new float[]{posX, posY, wallAngle};
    }

    /**
     * Calcule la position et rotation d'un thermostat sur un mur spécifique
     * @param wallId ID du mur (0-3 pour rectangulaire, 0-N pour irrégulière)
     * @param distanceOnWall Distance depuis le début du mur (en pouces)
     * @return Position et rotation [x, y, rotation]
     */
    public float[] calculateThermostatPositionOnWall(int wallId, float distanceOnWall) {
        if (!isIrregular) {
            return calculateThermostatPositionOnRectangularWall(wallId, distanceOnWall);
        } else {
            return calculateThermostatPositionOnIrregularWall(wallId, distanceOnWall);
        }
    }
    
    /**
     * Calcule la position du thermostat sur un mur rectangulaire
     */
    private float[] calculateThermostatPositionOnRectangularWall(int wallId, float distanceOnWall) {
        if (dimensions == null || dimensions.isEmpty()) {
            return new float[]{0, 0, 0};
        }

        float roomWidth = dimensions.get(0).getX();
        float roomHeight = dimensions.get(0).getY();
        float x = 0;
        float y = 0;
        float rotation = 0;
        
        System.out.println("  [Room.calculateThermostat] wallId=" + wallId + ", distance=" + distanceOnWall + ", room=" + roomWidth + "x" + roomHeight);
        
        // Décalage pour que le thermostat soit légèrement à l'intérieur
        float offset = 5.0f; // 5 pouces à l'intérieur du mur
        
        switch (wallId) {
            case 0: // Mur du BAS (Bottom) - Y=0 dans le système monde
                x = distanceOnWall;
                y = offset;
                rotation = 180;
                break;
                
            case 1: // Mur de droite (Right)
                x = roomWidth - offset;
                y = distanceOnWall;
                rotation = 90;
                break;
                
            case 2: // Mur du HAUT (Top) - Y=roomHeight dans le système monde
                x = distanceOnWall;
                y = roomHeight - offset;
                rotation = 0;
                break;
                
            case 3: // Mur de gauche (Left)
                x = offset;
                y = distanceOnWall;
                rotation = 270;
                break;
        }
        
        System.out.println("  [Room.calculateThermostat] Position calculée: (" + x + ", " + y + ") rotation=" + rotation);
        
        return new float[]{x, y, rotation};
    }
    
    /**
     * Calcule la position du thermostat sur un mur irrégulier
     */
    private float[] calculateThermostatPositionOnIrregularWall(int wallId, float distanceOnWall) {
        if (wallId < 0 || wallId >= polygonPoints.size()) {
            return new float[]{0, 0, 0};
        }
        
        Position p1 = polygonPoints.get(wallId);
        Position p2 = polygonPoints.get((wallId + 1) % polygonPoints.size());
        
        float x1 = p1.getX();
        float y1 = p1.getY();
        float x2 = p2.getX();
        float y2 = p2.getY();
        
        // Vecteur du mur
        float wallDx = x2 - x1;
        float wallDy = y2 - y1;
        float wallLen = (float) Math.sqrt(wallDx * wallDx + wallDy * wallDy);
        float wallDirX = wallDx / wallLen;
        float wallDirY = wallDy / wallLen;
        
        // Angle du mur
        float wallAngle = (float) Math.toDegrees(Math.atan2(wallDy, wallDx));
        
        // Point sur le mur à la distance spécifiée
        float posX = x1 + wallDirX * distanceOnWall;
        float posY = y1 + wallDirY * distanceOnWall;
        
        return new float[]{posX, posY, wallAngle};
    }
    
    /**
     * Trouve le mur du polygone le plus proche pour placer un thermostat
     * Retourne l'ID du mur et la distance le long de ce mur
     */
    public ThermostatWallInfo findClosestWallForThermostat(float mouseX, float mouseY) {
        if (!isIrregular || polygonPoints.size() < 2) {
            return null;
        }
        
        int closestWallId = -1;
        float minDistance = Float.MAX_VALUE;
        float distanceAlongWall = 0;
        int n = polygonPoints.size();
        
        // Parcourir tous les murs pour trouver le plus proche
        for (int i = 0; i < n; i++) {
            Position p1 = polygonPoints.get(i);
            Position p2 = polygonPoints.get((i + 1) % n);
            
            float x1 = p1.getX();
            float y1 = p1.getY();
            float x2 = p2.getX();
            float y2 = p2.getY();
            
            // Vecteur du mur
            float wallDx = x2 - x1;
            float wallDy = y2 - y1;
            float wallLen = (float) Math.sqrt(wallDx * wallDx + wallDy * wallDy);
            float wallDirX = wallDx / wallLen;
            float wallDirY = wallDy / wallLen;
            
            // Projeter la position de la souris sur le mur
            float mouseToP1_X = mouseX - x1;
            float mouseToP1_Y = mouseY - y1;
            
            // Projection scalaire sur le mur
            float projection = mouseToP1_X * wallDirX + mouseToP1_Y * wallDirY;
            
            // Clamper pour rester sur le mur
            projection = Math.max(0, Math.min(wallLen, projection));
            
            // Point projeté sur le mur
            float projX = x1 + wallDirX * projection;
            float projY = y1 + wallDirY * projection;
            
            // Distance du point de la souris au point projeté
            float dx = mouseX - projX;
            float dy = mouseY - projY;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            
            if (distance < minDistance) {
                minDistance = distance;
                closestWallId = i;
                distanceAlongWall = projection;
            }
        }
        
        return new ThermostatWallInfo(closestWallId, distanceAlongWall);
    }
    
    /**
     * Classe pour retourner les infos de mur et distance pour un thermostat
     */
    public static class ThermostatWallInfo {
        public int wallId;
        public float distanceOnWall;
        
        public ThermostatWallInfo(int wallId, float distanceOnWall) {
            this.wallId = wallId;
            this.distanceOnWall = distanceOnWall;
        }
    }

    public Membrane getMembrane() {
        return membrane;
    }

    public void setMembrane(Membrane membrane) {
        this.membrane = membrane;
    }

    public IHeatingWireReadOnly getHeatingWire() {
        return heatingWire;
    }

    public void setHeatingWire(HeatingWire heatingWire) {
        this.heatingWire = heatingWire;
    }

    /**
     * Génère une membrane pour cette pièce avec un certain espacement.
     * @param spacing espacement entre intersections, en pouces
     */
    public void generateMembrane(float spacing) {
        if (spacing <= 0) {
            return;
        }

        float minX, minY, maxX, maxY;

        if (isIrregular()) {
            float[] bounds = getPolygonBounds();
            minX = bounds[0];
            minY = bounds[1];
            maxX = bounds[2];
            maxY = bounds[3];
        } else {
            if (dimensions == null || dimensions.isEmpty()) {
                Membrane empty = new Membrane();
                empty.setOrigin(new Position(0, 0));
                empty.setSpacing(spacing);
                empty.setDimensions(new ArrayList<>());
                this.membrane = empty;
                return;
            }
            minX = 0;
            minY = 0;
            Position size = dimensions.get(0);
            maxX = size.getX();
            maxY = size.getY();
        }


        Membrane newMembrane = new Membrane();
        newMembrane.setOrigin(new Position(minX, minY));
        newMembrane.setSpacing(spacing);
        newMembrane.setDimensions(new ArrayList<>()); // new ArrayList<Intersection>()

        int nextId = 1;

        for (float x = minX; x <= maxX; x += spacing) {
            for (float y = minY; y <= maxY; y += spacing) {
                boolean inside = isIrregular()
                        ? isPointInsidePolygon(x, y)
                        : (x >= minX && x <= maxX && y >= minY && y <= maxY);

                if (!inside) continue;

                Position pos = new Position(x, y);
                Intersection intersection = new Intersection(nextId++, pos);

                // Marquer invalide si trop près d'un meuble / élément / élément chauffant
                if (isIntersectionTooCloseToObstacles(pos, spacing / 2f)) {
                    intersection.setValid(false);
                }

                newMembrane.getDimensions().add(intersection);

            }
        }

        this.membrane = newMembrane;
    }

    public boolean isPointOnObstacle(Position pos) {
        if (pos == null) return false;

        float margin;
        if (membrane != null) {
            margin = membrane.getSpacing() / 2f;
        } else {
            margin = 1.0f;
        }

        return isIntersectionTooCloseToObstacles(pos, margin);
    }


    /**
     * Retourne true si l'intersection est trop proche d'un meuble,
     * d'un élément divers ou d'un élément chauffant.
     */
    private boolean isIntersectionTooCloseToObstacles(Position pos, float margin) {
        if (pos == null) {
            return false;
        }

        // Meubles
        for (Furniture furniture : furnitures) {
            if (furniture == null || furniture.getPosition() == null || furniture.getDimension() == null) {
                continue;
            }

            FurnitureType type = furniture.getType();
            // Placard et Armoire : on autorise la membrane/fil à passer dessous
            if (type == FurnitureType.Placard || type == FurnitureType.Armoire) {
                continue;
            }

            if (isPointInsideOrNearRect(pos, furniture.getPosition(), furniture.getDimension(), margin)) {
                return true;
            }
        }

        // Éléments divers (drains, etc.)
        for (DiversElement element : elements) {
            if (element == null || element.getPosition() == null || element.getDimension() == null) {
                continue;
            }

            if (isPointInsideOrNearRect(pos, element.getPosition(), element.getDimension(), margin)) {
                return true;
            }
        }

        // Éléments chauffants
        for (HeatingElement element : heatingElements) {
            if (element == null || element.getPosition() == null || element.getDimension() == null) {
                continue;
            }

            if (isPointInsideOrNearRect(pos, element.getPosition(), element.getDimension(), margin)) {
                return true;
            }
        }

        return false;
    }


    /**
     * Retourne true si le point p est à l'intérieur (ou dans la marge) d'un rectangle.
     */
    private boolean isPointInsideOrNearRect(Position p, Position rectPos, Dimension rectDim, float margin) {
        if (p == null || rectPos == null || rectDim == null) {
            return false;
        }

        float xMin = rectPos.getX() - margin;
        float yMin = rectPos.getY() - margin;
        float xMax = rectPos.getX() + rectDim.getWidth() + margin;
        float yMax = rectPos.getY() + rectDim.getLenght() + margin;

        return p.getX() >= xMin && p.getX() <= xMax
            && p.getY() >= yMin && p.getY() <= yMax;
    }


    /**
     * Génère (ou régénère) le fil chauffant en fonction de la membrane.
     * @param targetLengthInInches longueur cible du fil en pouces
     */
    public void generateHeatingWire(float targetLengthInInches) {
        if (membrane == null || targetLengthInInches <= 0) {
            return;
        }

        HeatingWire wire = new HeatingWire(targetLengthInInches);

        // TODO plus tard : remplir wire.addIntersection(...)
        // avec un vrai serpentin basé sur membrane.getDimensions()

        this.heatingWire = wire;
    }

    public void resetHeatingWire() {
        if (heatingWire != null) {
            heatingWire.clearIntersections();
            System.out.println("[Room] resetHeatingWire : chemin vidé");
        }
    }


        /**
     * Vérifie si un point est trop proche d'un élément chauffant (8").
     */
    private boolean isTooCloseToHeatingElements(Position pos) {
        if (pos == null) return false;

        for (HeatingElement element : heatingElements) {
            if (element == null || element.getPosition() == null || element.getDimension() == null) {
                continue;
            }

            if (isPointInsideOrNearRect(pos, element.getPosition(), element.getDimension(), MIN_DIST_TO_HEATING_ELEMENT)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Vérifie si un point est trop proche d'un drain / drain de toilette.
     * - Douche, Bain, Vanite → 6"
     * - Toilette → 10"
     * - DiversElement → 6" par défaut
     */
    private boolean isTooCloseToDrains(Position pos) {
        if (pos == null) return false;

        // Drains liés aux meubles
        for (Furniture furniture : furnitures) {
            if (furniture == null || furniture.getPosition() == null || furniture.getDimension() == null) {
                continue;
            }

            FurnitureType type = furniture.getType();
            float margin = -1f;

            if (type == FurnitureType.Toilette) {
                margin = MIN_DIST_TO_TOILET_DRAIN;
            } else if (type == FurnitureType.Douche ||
                       type == FurnitureType.Bain ||
                       type == FurnitureType.Vanite) {
                margin = MIN_DIST_TO_DRAIN;
            } else {
                // autres meubles → pas considérés comme drains ici
                continue;
            }

            if (isPointInsideOrNearRect(pos, furniture.getPosition(), furniture.getDimension(), margin)) {
                return true;
            }
        }

        // Drains dans DiversElement (si tu as des siphons / grilles, etc.)
        for (DiversElement element : elements) {
            if (element == null || element.getPosition() == null || element.getDimension() == null) {
                continue;
            }
            if (isPointInsideOrNearRect(pos, element.getPosition(), element.getDimension(), MIN_DIST_TO_DRAIN)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Vérifie si un point est trop proche d'un mur ou d'un meuble (3").
     * - Murs : distance au contour de la pièce
     * - Meubles : tous sauf Placard / Armoire et meubles avec drain
     * Le fil NE DOIT PAS passer sous les meubles sans drain.
     */
    private boolean isTooCloseToWallsOrFurniture(Position pos) {
        if (pos == null) return false;

        // 1) Distance aux murs
        if (isIrregular) {
            if (polygonPoints != null && polygonPoints.size() >= 2) {
                for (int i = 0; i < polygonPoints.size(); i++) {
                    Position a = polygonPoints.get(i);
                    Position b = polygonPoints.get((i + 1) % polygonPoints.size());
                    float dist = distancePointToSegment(pos, a, b);
                    if (dist < MIN_DIST_TO_WALL_OR_FURN) {
                        return true;
                    }
                }
            }
        } else {
            if (dimensions != null && !dimensions.isEmpty()) {
                Position size = dimensions.get(0);
                float width  = size.getX();
                float height = size.getY();
                float x = pos.getX();
                float y = pos.getY();

                float distLeft   = x;
                float distRight  = width  - x;
                float distTop    = y;
                float distBottom = height - y;

                float minDistWall = Math.min(Math.min(distLeft, distRight), Math.min(distTop, distBottom));
                if (minDistWall < MIN_DIST_TO_WALL_OR_FURN) {
                    return true;
                }
            }
        }

        // 2) Distance aux meubles (sauf Placard / Armoire)
        // Le fil NE DOIT PAS passer sous les meubles sans drain
        for (Furniture furniture : furnitures) {
            if (furniture == null || furniture.getPosition() == null || furniture.getDimension() == null) {
                continue;
            }

            FurnitureType type = furniture.getType();
            // Seuls Placard et Armoire permettent au fil de passer dessous
            if (type == FurnitureType.Placard || type == FurnitureType.Armoire) {
                continue;
            }

            // Pour les autres meubles SANS drain, le fil ne doit pas passer dessous (distance minimale 3")
            // Pour les meubles AVEC drain, la contrainte est gérée par isTooCloseToDrains
            if (!furniture.hasDrain()) {
                // Le fil ne doit pas passer sous ce meuble ni être à moins de 3" de distance
                if (isPointInsideOrNearRect(pos, furniture.getPosition(), furniture.getDimension(), MIN_DIST_TO_WALL_OR_FURN)) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Distance d'un point à un segment AB (pour les murs irréguliers).
     */
    private float distancePointToSegment(Position p, Position a, Position b) {
        if (p == null || a == null || b == null) {
            return Float.MAX_VALUE;
        }

        float px = p.getX();
        float py = p.getY();
        float ax = a.getX();
        float ay = a.getY();
        float bx = b.getX();
        float by = b.getY();

        float dx = bx - ax;
        float dy = by - ay;
        if (Math.abs(dx) < 1e-6f && Math.abs(dy) < 1e-6f) {
            float dxp = px - ax;
            float dyp = py - ay;
            return (float)Math.sqrt(dxp * dxp + dyp * dyp);
        }

        float t = ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy);
        t = Math.max(0f, Math.min(1f, t));

        float projX = ax + t * dx;
        float projY = ay + t * dy;

        float ddx = px - projX;
        float ddy = py - projY;
        return (float)Math.sqrt(ddx * ddx + ddy * ddy);
    }

    /**
     * Vérifie si l'ajout de "next" prolongerait un segment droit au-delà de 10 pieds.
     */
    private boolean wouldExceedStraightRun(HeatingWire wire, Intersection next) {
        if (wire == null || next == null || next.getPosition() == null) {
            return false;
        }

        java.util.List<Intersection> list = wire.getListOfIntersections();
        if (list == null || list.isEmpty()) {
            return false;
        }

        Intersection last = list.get(list.size() - 1);
        if (last == null || last.getPosition() == null) {
            return false;
        }

        Position lp = last.getPosition();
        Position np = next.getPosition();
        float dx1 = np.getX() - lp.getX();
        float dy1 = np.getY() - lp.getY();

        if (Math.abs(dx1) < 1e-6f && Math.abs(dy1) < 1e-6f) {
            return false;
        }

        boolean horizontal = Math.abs(dx1) >= Math.abs(dy1);
        float straightLen = (float)Math.sqrt(dx1 * dx1 + dy1 * dy1);

        // On remonte tant que les segments restent horizontaux ou verticaux dans la même direction
        for (int i = list.size() - 1; i > 0; i--) {
            Intersection a = list.get(i);
            Intersection b = list.get(i - 1);
            if (a == null || b == null || a.getPosition() == null || b.getPosition() == null) {
                continue;
            }

            float ax = a.getPosition().getX();
            float ay = a.getPosition().getY();
            float bx = b.getPosition().getX();
            float by = b.getPosition().getY();

            float dx = ax - bx;
            float dy = ay - by;

            if (horizontal) {
                if (Math.abs(dy) > 1e-3f) {
                    break; // changement de direction
                }
            } else {
                if (Math.abs(dx) > 1e-3f) {
                    break; // changement de direction
                }
            }

            straightLen += (float)Math.sqrt(dx * dx + dy * dy);
            if (straightLen > MAX_STRAIGHT_RUN_INCHES) {
                return true;
            }
        }

        return straightLen > MAX_STRAIGHT_RUN_INCHES;
    }

    /**
     * Vérifie que le point "next" respecte toutes les contraintes locales
     * (distances, obstacles, auto-croisement, segments droits).
     * La contrainte de longueur totale de fil est gérée ailleurs.
     */
    private boolean isWirePointRespectingConstraints(HeatingWire wire, Intersection next, boolean isFirstPoint) {
        if (wire == null || next == null || next.getPosition() == null) {
            return false;
        }

        Position p = next.getPosition();

        // Distances aux différents éléments
        if (isTooCloseToHeatingElements(p)) {
            // System.out.println("[Room] Contrainte: trop proche d'un autre élément chauffant (< " + MIN_DIST_TO_HEATING_ELEMENT + "\")");
            return false;
        }

        if (isTooCloseToDrains(p)) {
            // System.out.println("[Room] Contrainte: trop proche d'un drain");
            return false;
        }

        if (isTooCloseToWallsOrFurniture(p)) {
            // System.out.println("[Room] Contrainte: trop proche d'un mur ou d'un meuble (< " + MIN_DIST_TO_WALL_OR_FURN + "\")");
            return false;
        }

        // Pas d'autre fil dans la pièce pour le moment → contrainte "3\" d'un autre fil"
        // triviale. Si plus tard tu as plusieurs HeatingWire, tu pourras compléter ici.

        if (isFirstPoint) {
            // Pas de segment encore, on ne vérifie pas les collisions / segments droits
            return true;
        }

        java.util.List<Intersection> list = wire.getListOfIntersections();
        if (list == null || list.isEmpty()) {
            return true;
        }

        Intersection last = list.get(list.size() - 1);
        if (last != null && last.getPosition() != null) {
            // Ne doit pas traverser un obstacle
            if (segmentCrossesObstacle(last.getPosition(), p)) {
                // System.out.println("[Room] Contrainte: segment traverse un obstacle");
                return false;
            }
        }

        // Segment droit max 10 pieds
        if (wouldExceedStraightRun(wire, next)) {
            // System.out.println("[Room] Contrainte: segment droit > " + MAX_STRAIGHT_RUN_INCHES + " pouces");
            return false;
        }

        // Pas de croisement avec le fil lui-même
        if (wouldCreateCollision(wire, next)) {
            System.out.println("[Room] Contrainte: croisement avec le fil existant");
            return false;
        }

        return true;
    }


    /**
     * Ajoute une intersection au chemin du fil chauffant.
     * - Le premier point doit être collé à un mur
     * - On respecte la longueur maximale du fil
     */
    public void appendHeatingWireIntersection(int intersectionId) {
        appendHeatingWireIntersectionBool(intersectionId);
    }




    /**
     * Vérifie si une intersection correspond à la position d'un thermostat.
     * On utilise une petite tolérance pour éviter les problèmes d'arrondis.
     */
    private boolean isIntersectionOnThermostat(Intersection inter) {
        if (inter == null || inter.getPosition() == null) {
            return false;
        }
        if (thermostats == null || thermostats.isEmpty()) {
            return false;
        }

        Position p = inter.getPosition();
        float x = p.getX();
        float y = p.getY();

        // Tolérance en pouces (à ajuster si besoin)
        float eps = 1.0f;
        float eps2 = eps * eps;

        for (Thermostat t : thermostats) {
            if (t == null || t.getPosition() == null) {
                continue;
            }
            Position tp = t.getPosition();
            float dx = tp.getX() - x;
            float dy = tp.getY() - y;
            float dist2 = dx * dx + dy * dy;

            if (dist2 <= eps2) {
                return true;
            }
        }

        return false;
    }

    private boolean wouldCreateCollision(HeatingWire wire, Intersection next) {
        java.util.List<Intersection> list = wire.getListOfIntersections();
        if (list == null || list.size() < 2 || next == null || next.getPosition() == null) {
            return false;
        }

        Intersection last = list.get(list.size() - 1);
        if (last == null || last.getPosition() == null) return false;

        Position p3 = last.getPosition();
        Position p4 = next.getPosition();

        for (int i = 0; i < list.size() - 1; i++) {
            Intersection a = list.get(i);
            Intersection b = list.get(i + 1);
            if (a == null || b == null || a.getPosition() == null || b.getPosition() == null) continue;

            // On ignore le segment adjacent au dernier point (pas de collision "partagée" normale)
            if (a == last || b == last) {
                continue;
            }

            Position p1 = a.getPosition();
            Position p2 = b.getPosition();

            if (segmentsIntersect(p1.getX(), p1.getY(), p2.getX(), p2.getY(),
                                p3.getX(), p3.getY(), p4.getX(), p4.getY())) {
                return true;
            }
        }

        return false;
    }

    private boolean segmentsIntersect(float x1, float y1, float x2, float y2,
                                    float x3, float y3, float x4, float y4) {
        int o1 = orientation(x1, y1, x2, y2, x3, y3);
        int o2 = orientation(x1, y1, x2, y2, x4, y4);
        int o3 = orientation(x3, y3, x4, y4, x1, y1);
        int o4 = orientation(x3, y3, x4, y4, x2, y2);

        if (o1 != o2 && o3 != o4) return true;

        if (o1 == 0 && onSegment(x1, y1, x3, y3, x2, y2)) return true;
        if (o2 == 0 && onSegment(x1, y1, x4, y4, x2, y2)) return true;
        if (o3 == 0 && onSegment(x3, y3, x1, y1, x4, y4)) return true;
        if (o4 == 0 && onSegment(x3, y3, x2, y2, x4, y4)) return true;

        return false;
    }

    private int orientation(float ax, float ay, float bx, float by, float cx, float cy) {
        float val = (by - ay) * (cx - bx) - (bx - ax) * (cy - by);
        if (Math.abs(val) < 1e-6) return 0;
        return (val > 0) ? 1 : 2;
    }

    private boolean onSegment(float ax, float ay, float px, float py, float bx, float by) {
        return px <= Math.max(ax, bx) + 1e-6 && px + 1e-6 >= Math.min(ax, bx)
            && py <= Math.max(ay, by) + 1e-6 && py + 1e-6 >= Math.min(ay, by);
    }

    /**
     * Calcule la longueur actuelle du chemin du fil (en pouces).
     */
    private float computeWirePathLength(HeatingWire wire) {
        float total = 0f;
        java.util.List<Intersection> list = wire.getListOfIntersections();
        if (list == null || list.size() < 2) return 0f;

        for (int i = 0; i < list.size() - 1; i++) {
            Intersection a = list.get(i);
            Intersection b = list.get(i + 1);
            if (a == null || b == null || a.getPosition() == null || b.getPosition() == null) continue;

            float dx = b.getPosition().getX() - a.getPosition().getX();
            float dy = b.getPosition().getY() - a.getPosition().getY();
            total += (float)Math.sqrt(dx*dx + dy*dy);
        }

        return total;
    }

    /**
     * Retourne true si le fait d'ajouter l'intersection 'next' dépasserait
     * la longueur cible du fil.
     */
    private boolean wouldExceedWireLength(HeatingWire wire, Intersection next) {
        float currentLength = computeWirePathLength(wire);

        java.util.List<Intersection> list = wire.getListOfIntersections();
        if (list == null || list.isEmpty() || next == null || next.getPosition() == null) {
            return false;
        }

        Intersection last = list.get(list.size() - 1);
        if (last == null || last.getPosition() == null) return false;

        float dx = next.getPosition().getX() - last.getPosition().getX();
        float dy = next.getPosition().getY() - last.getPosition().getY();
        float delta = (float)Math.sqrt(dx*dx + dy*dy);

        return (currentLength + delta) > wire.getLength();
    }


    /**
     * Génère automatiquement un fil chauffant en serpentin sur la membrane.
     * @param maxLength longueur max du fil (en pouces)
     * @return true si généré correctement, false si trop long / erreur
     */
    // public boolean generateAutoHeatingWire(float maxLength) {
    //     if (membrane == null || membrane.getDimensions() == null) {
    //         System.out.println("[Room] Impossible de générer le fil : pas de membrane");
    //         return false;
    //     }
    //     if (thermostats == null || thermostats.isEmpty()) {
    //         System.out.println("[Room] Impossible de générer le fil : aucun thermostat");
    //         return false;
    //     }

    //     final List<Intersection> points = membrane.getDimensions();
    //     if (points == null || points.isEmpty()) {
    //         System.out.println("[Room] Impossible de générer : membrane vide");
    //         return false;
    //     }
    //     if (maxLength <= 0) {
    //         System.out.println("[Room] Longueur max invalide : " + maxLength);
    //         return false;
    //     }

    //     final float spacing = membrane.getSpacing();
    //     if (spacing <= 0) {
    //         System.out.println("[Room] Spacing invalide : " + spacing);
    //         return false;
    //     }

    //     // =========================
    //     // EARLY-EXIT : fil manifestement trop long pour la pièce (saturation)
    //     // =========================
    //     int validCount = 0;
    //     for (Intersection it : points) {
    //         if (it == null || it.getPosition() == null) continue;
    //         if (!it.isValid()) continue;
    //         validCount++;
    //     }
    //     if (validCount <= 1) {
    //         System.out.println("[Room] Génération impossible : pas assez de points valides");
    //         return false;
    //     }

    //     // estimation optimiste : ~1 segment par point (ordre de grandeur), marge 10%
    //     final float maxPossibleLen = validCount * spacing;
    //     final float maxAllowedLen = maxPossibleLen * 0.90f;
    //     if (maxLength > maxAllowedLen) {
    //         System.out.println("[Room] Génération impossible : fil trop long pour la surface ("
    //                 + maxLength + " > " + maxAllowedLen + ")");
    //         return false;
    //     }

    //     final HeatingWire newWire = new HeatingWire(maxLength);

    //     // =========================
    //     // 1) Grille robuste
    //     // =========================
    //     float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
    //     float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;

    //     for (Intersection it : points) {
    //         if (it == null || it.getPosition() == null) continue;
    //         float x = it.getPosition().getX();
    //         float y = it.getPosition().getY();
    //         if (x < minX) minX = x;
    //         if (y < minY) minY = y;
    //         if (x > maxX) maxX = x;
    //         if (y > maxY) maxY = y;
    //     }

    //     final float fMinX = minX, fMinY = minY, fMaxX = maxX, fMaxY = maxY;
    //     final int cols = Math.max(1, Math.round((fMaxX - fMinX) / spacing) + 1);
    //     final int rows = Math.max(1, Math.round((fMaxY - fMinY) / spacing) + 1);
    //     final Intersection[] grid = new Intersection[rows * cols];

    //     for (Intersection it : points) {
    //         if (it == null || it.getPosition() == null) continue;
    //         int c = Math.round((it.getPosition().getX() - fMinX) / spacing);
    //         int r = Math.round((it.getPosition().getY() - fMinY) / spacing);
    //         if (r < 0 || r >= rows || c < 0 || c >= cols) continue;
    //         int idx = r * cols + c;
    //         if (grid[idx] == null) grid[idx] = it;
    //     }

    //     java.util.function.BiFunction<Integer, Integer, Intersection> getExact = (rr, cc) -> {
    //         if (rr < 0 || rr >= rows || cc < 0 || cc >= cols) return null;
    //         return grid[rr * cols + cc];
    //     };

    //     java.util.function.BiFunction<Integer, Integer, Intersection> getNear = (rr, cc) -> {
    //         Intersection it = getExact.apply(rr, cc);
    //         if (it != null) return it;
    //         for (int rad = 1; rad <= 2; rad++) {
    //             for (int dr = -rad; dr <= rad; dr++) {
    //                 for (int dc = -rad; dc <= rad; dc++) {
    //                     if (dr == 0 && dc == 0) continue;
    //                     it = getExact.apply(rr + dr, cc + dc);
    //                     if (it != null) return it;
    //                 }
    //             }
    //         }
    //         return null;
    //     };

    //     java.util.function.Function<Intersection, int[]> toCell = (it) -> {
    //         if (it == null || it.getPosition() == null) return new int[]{-1, -1};
    //         int cc = Math.round((it.getPosition().getX() - fMinX) / spacing);
    //         int rr = Math.round((it.getPosition().getY() - fMinY) / spacing);
    //         if (rr < 0 || rr >= rows || cc < 0 || cc >= cols) return new int[]{-1, -1};
    //         return new int[]{rr, cc};
    //     };

    //     // =========================
    //     // 2) Départ : Intersection la plus proche du thermostat
    //     // =========================
    //     final Thermostat thermo = thermostats.get(0);
    //     final Position tPos = thermo.getPosition();
    //     if (tPos == null) {
    //         System.out.println("[Room] Thermostat sans position");
    //         return false;
    //     }

    //     Intersection start = null;
    //     float bestD2 = Float.MAX_VALUE;

    //     for (Intersection it : points) {
    //         if (it == null || it.getPosition() == null) continue;
    //         if (!it.isValid()) continue;
    //         float dx = it.getPosition().getX() - tPos.getX();
    //         float dy = it.getPosition().getY() - tPos.getY();
    //         float d2 = dx * dx + dy * dy;
    //         if (d2 < bestD2) {
    //             bestD2 = d2;
    //             start = it;
    //         }
    //     }

    //     if (start == null) {
    //         System.out.println("[Room] Aucun point membrane valide proche du thermostat");
    //         return false;
    //     }

    //     int[] startRC = toCell.apply(start);
    //     if (startRC[0] < 0) {
    //         System.out.println("[Room] Point départ hors grille");
    //         return false;
    //     }

    //     // Départ = cas spécial : on ne bloque pas sur les contraintes “distance”
    //     if (!start.isValid()) {
    //         System.out.println("[Room] Point départ invalide (membrane)");
    //         return false;
    //     }

    //     final java.util.HashSet<Intersection> used = new java.util.HashSet<>();
    //     newWire.getListOfIntersections().add(start);
    //     used.add(start);

    //     int r = startRC[0];
    //     int c = startRC[1];

    //     // =========================
    //     // 3) Serpentin : band + shift
    //     // =========================
    //     int wallId = thermo.getWallId();

    //     int bandDr = 0, bandDc = 0;
    //     int shiftR = 0, shiftC = 0;

    //     if (wallId == 0) {
    //         shiftR = +1; shiftC = 0;
    //         bandDr = 0;  bandDc = +1;
    //     } else if (wallId == 2) {
    //         shiftR = -1; shiftC = 0;
    //         bandDr = 0;  bandDc = +1;
    //     } else if (wallId == 1) {
    //         shiftR = 0;  shiftC = -1;
    //         bandDr = +1; bandDc = 0;
    //     } else if (wallId == 3) {
    //         shiftR = 0;  shiftC = +1;
    //         bandDr = +1; bandDc = 0;
    //     } else {
    //         shiftR = +1; shiftC = 0;
    //         bandDr = 0;  bandDc = +1;
    //     }

    //     final int leftDr  = -bandDc;
    //     final int leftDc  =  bandDr;
    //     final int rightDr =  bandDc;
    //     final int rightDc = -bandDr;

    //     // =========================
    //     // 4) Ajout + longueur exacte (OPTI 1 + micro optis)
    //     // =========================
    //     final float EPS = 1e-3f;
    //     final float[] curLen = new float[]{0f}; // wrapper mutable

    //     final int[][] DIRS4 = new int[][]{{+1,0},{-1,0},{0,+1},{0,-1}};

    //     java.util.function.Function<Intersection, Float> distFromLast = (cand) -> {
    //         List<Intersection> list = newWire.getListOfIntersections();
    //         Intersection last = list.get(list.size() - 1);
    //         float dx = cand.getPosition().getX() - last.getPosition().getX();
    //         float dy = cand.getPosition().getY() - last.getPosition().getY();
    //         return (float) Math.sqrt(dx * dx + dy * dy);
    //     };

    //     java.util.function.Supplier<Boolean> popLast = () -> {
    //         List<Intersection> list = newWire.getListOfIntersections();
    //         if (list.size() <= 1) return false;

    //         Intersection last = list.get(list.size() - 1);
    //         Intersection prev = list.get(list.size() - 2);

    //         if (last != null && last.getPosition() != null && prev != null && prev.getPosition() != null) {
    //             float dx = last.getPosition().getX() - prev.getPosition().getX();
    //             float dy = last.getPosition().getY() - prev.getPosition().getY();
    //             float seg = (float) Math.sqrt(dx * dx + dy * dy);
    //             curLen[0] -= seg;
    //             if (curLen[0] < 0) curLen[0] = 0f;
    //         }

    //         list.remove(list.size() - 1);
    //         used.remove(last);
    //         return true;
    //     };

    //     final int LOOKAHEAD_MAX = 10;

    //     java.util.function.Function<Intersection, Boolean> wouldEnterTrap = (Intersection cand) -> {
    //         if (cand == null || cand.getPosition() == null || !cand.isValid()) return true;

    //         List<Intersection> list = newWire.getListOfIntersections();
    //         Intersection cur = list.get(list.size() - 1);
    //         if (cur == null || cur.getPosition() == null) return true;

    //         int[] curRC = toCell.apply(cur);
    //         int[] candRC = toCell.apply(cand);
    //         int cr = curRC[0], cc0 = curRC[1];
    //         int r0 = candRC[0], c0 = candRC[1];
    //         if (r0 < 0 || c0 < 0) return true;

    //         list.add(cand);

    //         class ExitScan { int count; int nr; int nc; }

    //         java.util.function.Function<int[], ExitScan> scanExcludingPrev = (int[] state) -> {
    //             int rr = state[0], cc = state[1], pr = state[2], pc = state[3];
    //             ExitScan res = new ExitScan();
    //             for (int[] d : DIRS4) {
    //                 int nr = rr + d[0];
    //                 int nc = cc + d[1];
    //                 if (nr == pr && nc == pc) continue;

    //                 Intersection n = getNear.apply(nr, nc);
    //                 if (n == null || n.getPosition() == null) continue;
    //                 if (!n.isValid()) continue;
    //                 if (used.contains(n)) continue;
    //                 if (!isWirePointRespectingConstraints(newWire, n, false)) continue;

    //                 res.count++;
    //                 if (res.count == 1) { res.nr = nr; res.nc = nc; }
    //                 if (res.count >= 2) break;
    //             }
    //             return res;
    //         };

    //         ExitScan s0 = scanExcludingPrev.apply(new int[]{r0, c0, cr, cc0});
    //         if (s0.count == 0) { list.remove(list.size() - 1); return true; }
    //         if (s0.count >= 2) { list.remove(list.size() - 1); return false; }

    //         int atR = r0, atC = c0;
    //         int nextR = s0.nr, nextC = s0.nc;

    //         for (int step = 0; step < LOOKAHEAD_MAX; step++) {
    //             ExitScan s = scanExcludingPrev.apply(new int[]{nextR, nextC, atR, atC});

    //             if (s.count == 0) { list.remove(list.size() - 1); return true; }
    //             if (s.count >= 2) { list.remove(list.size() - 1); return false; }

    //             atR = nextR; atC = nextC;
    //             nextR = s.nr; nextC = s.nc;
    //         }

    //         list.remove(list.size() - 1);
    //         return false;
    //     };

    //     java.util.function.Function<Intersection, Integer> freeDegree = (Intersection base) -> {
    //         if (base == null || base.getPosition() == null) return 0;
    //         int[] rcB = toCell.apply(base);
    //         int br = rcB[0], bc = rcB[1];
    //         if (br < 0) return 0;

    //         int deg = 0;
    //         for (int[] d : DIRS4) {
    //             Intersection n = getNear.apply(br + d[0], bc + d[1]);
    //             if (n == null || n.getPosition() == null) continue;
    //             if (!n.isValid()) continue;
    //             if (used.contains(n)) continue;
    //             if (!isWirePointRespectingConstraints(newWire, n, false)) continue;
    //             deg++;
    //         }
    //         return deg;
    //     };

    //     java.util.function.BiFunction<Intersection, Intersection, Integer> exitsExcludingPrev =
    //             (Intersection at, Intersection prev) -> {
    //                 if (at == null || at.getPosition() == null || !at.isValid()) return 0;
    //                 int[] a = toCell.apply(at);
    //                 if (a[0] < 0) return 0;
    //                 int[] p = (prev == null) ? new int[]{-999, -999} : toCell.apply(prev);

    //                 int exits = 0;
    //                 for (int[] d : DIRS4) {
    //                     int nr = a[0] + d[0];
    //                     int nc = a[1] + d[1];
    //                     if (nr == p[0] && nc == p[1]) continue;

    //                     Intersection n = getNear.apply(nr, nc);
    //                     if (n == null || n.getPosition() == null) continue;
    //                     if (!n.isValid()) continue;
    //                     if (used.contains(n)) continue;
    //                     if (!isWirePointRespectingConstraints(newWire, n, false)) continue;

    //                     exits++;
    //                 }
    //                 return exits;
    //             };

    //     java.util.function.Function<Intersection, Boolean> tryAdd = (cand) -> {
    //         if (cand == null || cand.getPosition() == null) return false;
    //         if (!cand.isValid()) return false;
    //         if (used.contains(cand)) return false;
    //         if (!isWirePointRespectingConstraints(newWire, cand, false)) return false;

    //         float remainLen = maxLength - curLen[0];

    //         if (remainLen > spacing * 2.0f) {
    //             List<Intersection> list = newWire.getListOfIntersections();
    //             Intersection prev = list.get(list.size() - 1);
    //             int exits = exitsExcludingPrev.apply(cand, prev);
    //             if (exits == 0) return false;
    //         }

    //         if (remainLen > spacing * 3f && wouldEnterTrap.apply(cand)) {
    //             return false;
    //         }

    //         float seg = distFromLast.apply(cand);

    //         if (curLen[0] + seg > maxLength + EPS) {
    //             float remain = maxLength - curLen[0];
    //             if (remain <= EPS) return true;

    //             List<Intersection> list = newWire.getListOfIntersections();
    //             Intersection last = list.get(list.size() - 1);

    //             float lx = last.getPosition().getX();
    //             float ly = last.getPosition().getY();
    //             float nx = cand.getPosition().getX();
    //             float ny = cand.getPosition().getY();

    //             float px = lx, py = ly;
    //             if (Math.abs(nx - lx) >= Math.abs(ny - ly)) {
    //                 float sign = (nx > lx) ? 1f : -1f;
    //                 px = lx + sign * remain;
    //                 py = ly;
    //             } else {
    //                 float sign = (ny > ly) ? 1f : -1f;
    //                 px = lx;
    //                 py = ly + sign * remain;
    //             }

    //             Intersection partial = new Intersection(new Position(px, py));
    //             if (!isWirePointRespectingConstraints(newWire, partial, false)) return false;

    //             list.add(partial);
    //             curLen[0] += remain;
    //             return true;
    //         }

    //         newWire.getListOfIntersections().add(cand);
    //         used.add(cand);
    //         curLen[0] += seg;
    //         return false;
    //     };

    //     // =========================
    //     // 5) Serpentin + backtrack limité
    //     // =========================
    //     class Turn { int index, r, c; Turn(int i, int rr, int cc){ index=i; r=rr; c=cc; } }
    //     java.util.ArrayDeque<Turn> turnStack = new java.util.ArrayDeque<>();

    //     final int MAX_BACKSTEPS = 20;
    //     int backSteps = 0;

    //     Intersection firstShift = getNear.apply(r + shiftR, c + shiftC);
    //     if (firstShift != null && firstShift.getPosition() != null && firstShift.isValid()
    //             && !used.contains(firstShift)
    //             && isWirePointRespectingConstraints(newWire, firstShift, false)) {
    //         Boolean done = tryAdd.apply(firstShift);
    //         if (done) { this.heatingWire = newWire; return true; }
    //         int[] rc = toCell.apply(firstShift);
    //         r = rc[0]; c = rc[1];
    //         backSteps = 0;
    //     }

    //     boolean forward = true;
    //     int safety = rows * cols * 30;
    //     boolean serpentinStopped = false;

    //     int lastMoveDr = 999, lastMoveDc = 999;

    //     while (safety-- > 0) {
    //         // si on a utilisé quasiment tous les points valides, inutile d’insister longtemps
    //         if (used.size() >= validCount - 2) {
    //             serpentinStopped = true;
    //             break;
    //         }

    //         int dr = bandDr, dc = bandDc;
    //         if (!forward) { dr = -dr; dc = -dc; }

    //         Intersection downTowardThermo = getNear.apply(r - shiftR, c - shiftC);
    //         if (downTowardThermo != null && downTowardThermo.getPosition() != null && downTowardThermo.isValid()
    //                 && !used.contains(downTowardThermo)
    //                 && isWirePointRespectingConstraints(newWire, downTowardThermo, false)) {

    //             int deg = freeDegree.apply(downTowardThermo);
    //             int mvDr = -shiftR, mvDc = -shiftC;
    //             boolean immediateReverse = (mvDr == -lastMoveDr && mvDc == -lastMoveDc);

    //             if (deg >= 2 && !immediateReverse) {
    //                 Boolean done = tryAdd.apply(downTowardThermo);
    //                 if (done) { this.heatingWire = newWire; return true; }
    //                 int[] rc = toCell.apply(downTowardThermo);
    //                 r = rc[0]; c = rc[1];
    //                 lastMoveDr = mvDr; lastMoveDc = mvDc;
    //                 turnStack.clear();
    //                 backSteps = 0;
    //                 continue;
    //             }
    //         }

    //         Intersection canShiftHere = getNear.apply(r + shiftR, c + shiftC);
    //         if (canShiftHere != null && canShiftHere.getPosition() != null && canShiftHere.isValid()
    //                 && !used.contains(canShiftHere)
    //                 && isWirePointRespectingConstraints(newWire, canShiftHere, false)) {
    //             turnStack.push(new Turn(newWire.getListOfIntersections().size() - 1, r, c));
    //         }

    //         Intersection next = getNear.apply(r + dr, c + dc);
    //         if (next != null && next.getPosition() != null && next.isValid()
    //                 && !used.contains(next)
    //                 && isWirePointRespectingConstraints(newWire, next, false)) {
    //             Boolean done = tryAdd.apply(next);
    //             if (done) { this.heatingWire = newWire; return true; }
    //             int[] rc = toCell.apply(next);
    //             r = rc[0]; c = rc[1];
    //             lastMoveDr = dr; lastMoveDc = dc;
    //             backSteps = 0;
    //             continue;
    //         }

    //         Intersection detourL = getNear.apply(r + leftDr, c + leftDc);
    //         if (detourL != null && detourL.getPosition() != null && detourL.isValid()
    //                 && !used.contains(detourL)
    //                 && isWirePointRespectingConstraints(newWire, detourL, false)) {
    //             int mvDr = leftDr, mvDc = leftDc;
    //             boolean immediateReverse = (mvDr == -lastMoveDr && mvDc == -lastMoveDc);
    //             if (!immediateReverse) {
    //                 Boolean done = tryAdd.apply(detourL);
    //                 if (done) { this.heatingWire = newWire; return true; }
    //                 int[] rc = toCell.apply(detourL);
    //                 r = rc[0]; c = rc[1];
    //                 lastMoveDr = mvDr; lastMoveDc = mvDc;
    //                 backSteps = 0;
    //                 continue;
    //             }
    //         }

    //         Intersection detourR = getNear.apply(r + rightDr, c + rightDc);
    //         if (detourR != null && detourR.getPosition() != null && detourR.isValid()
    //                 && !used.contains(detourR)
    //                 && isWirePointRespectingConstraints(newWire, detourR, false)) {
    //             int mvDr = rightDr, mvDc = rightDc;
    //             boolean immediateReverse = (mvDr == -lastMoveDr && mvDc == -lastMoveDc);
    //             if (!immediateReverse) {
    //                 Boolean done = tryAdd.apply(detourR);
    //                 if (done) { this.heatingWire = newWire; return true; }
    //                 int[] rc = toCell.apply(detourR);
    //                 r = rc[0]; c = rc[1];
    //                 lastMoveDr = mvDr; lastMoveDc = mvDc;
    //                 backSteps = 0;
    //                 continue;
    //             }
    //         }

    //         Intersection backInBand = getNear.apply(r - dr, c - dc);
    //         if (backInBand != null && backInBand.getPosition() != null && backInBand.isValid()
    //                 && !used.contains(backInBand)
    //                 && isWirePointRespectingConstraints(newWire, backInBand, false)) {

    //             int deg = freeDegree.apply(backInBand);
    //             int mvDr = -dr, mvDc = -dc;
    //             boolean immediateReverse = (mvDr == -lastMoveDr && mvDc == -lastMoveDc);

    //             if (deg >= 1 && !immediateReverse) {
    //                 forward = !forward;
    //                 Boolean done = tryAdd.apply(backInBand);
    //                 if (done) { this.heatingWire = newWire; return true; }
    //                 int[] rc = toCell.apply(backInBand);
    //                 r = rc[0]; c = rc[1];
    //                 lastMoveDr = mvDr; lastMoveDc = mvDc;
    //                 backSteps = 0;
    //                 continue;
    //             }
    //         }

    //         Intersection shift = getNear.apply(r + shiftR, c + shiftC);
    //         boolean shiftOk = shift != null && shift.getPosition() != null && shift.isValid()
    //                 && !used.contains(shift)
    //                 && isWirePointRespectingConstraints(newWire, shift, false);

    //         if (!shiftOk) {
    //             boolean found = false;
    //             while (!turnStack.isEmpty()) {
    //                 Turn t = turnStack.pop();

    //                 while (newWire.getListOfIntersections().size() - 1 > t.index) {
    //                     if (!popLast.get()) break;
    //                 }

    //                 r = t.r; c = t.c;

    //                 shift = getNear.apply(r + shiftR, c + shiftC);
    //                 shiftOk = shift != null && shift.getPosition() != null && shift.isValid()
    //                         && !used.contains(shift)
    //                         && isWirePointRespectingConstraints(newWire, shift, false);

    //                 if (shiftOk) { found = true; break; }
    //             }

    //             if (!found) {
    //                 if (backSteps < MAX_BACKSTEPS) {
    //                     if (popLast.get()) {
    //                         Intersection back = newWire.getListOfIntersections()
    //                                 .get(newWire.getListOfIntersections().size() - 1);
    //                         int[] rcBack = toCell.apply(back);
    //                         r = rcBack[0]; c = rcBack[1];
    //                         lastMoveDr = 999; lastMoveDc = 999;
    //                         backSteps++;
    //                         continue;
    //                     }
    //                 }
    //                 serpentinStopped = true;
    //                 break;
    //             }
    //         }

    //         Boolean done = tryAdd.apply(shift);
    //         if (done) { this.heatingWire = newWire; return true; }
    //         int[] rc = toCell.apply(shift);
    //         r = rc[0]; c = rc[1];

    //         lastMoveDr = shiftR; lastMoveDc = shiftC;
    //         forward = !forward;
    //         turnStack.clear();
    //         backSteps = 0;
    //     }

    //     // =========================
    //     // 6) Phase 2 : retour vers thermostat + poches
    //     // =========================
    //     if (serpentinStopped) {
    //         int pocketSafety = rows * cols * 12;

    //         while (pocketSafety-- > 0) {
    //             // si saturé, on sort vite
    //             if (used.size() >= validCount - 2) break;

    //             Intersection cur = newWire.getListOfIntersections()
    //                     .get(newWire.getListOfIntersections().size() - 1);
    //             if (cur == null || cur.getPosition() == null) break;

    //             int[] rcCur = toCell.apply(cur);
    //             int cr = rcCur[0], ccCur = rcCur[1];
    //             if (cr < 0) break;

    //             Intersection best = null;
    //             float bestScore = Float.MAX_VALUE;

    //             for (int[] d : DIRS4) {
    //                 int nr = cr + d[0];
    //                 int nc = ccCur + d[1];
    //                 if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) continue;

    //                 Intersection cand = getNear.apply(nr, nc);
    //                 if (cand == null || cand.getPosition() == null) continue;
    //                 if (!cand.isValid()) continue;
    //                 if (used.contains(cand)) continue;
    //                 if (!isWirePointRespectingConstraints(newWire, cand, false)) continue;

    //                 float remainLen = maxLength - curLen[0];

    //                 int exits = exitsExcludingPrev.apply(cand, cur);
    //                 if (remainLen > spacing * 2.0f && exits == 0) continue;

    //                 if (remainLen > spacing * 3f && wouldEnterTrap.apply(cand)) continue;

    //                 float dx = cand.getPosition().getX() - tPos.getX();
    //                 float dy = cand.getPosition().getY() - tPos.getY();
    //                 float dist2 = dx * dx + dy * dy;

    //                 int deg = freeDegree.apply(cand);
    //                 float score = dist2 - (deg * 400.0f);

    //                 if (score < bestScore) {
    //                     bestScore = score;
    //                     best = cand;
    //                 }
    //             }

    //             if (best == null) break;

    //             Boolean done = tryAdd.apply(best);
    //             if (done) { this.heatingWire = newWire; return true; }

    //             int[] rcB = toCell.apply(best);
    //             r = rcB[0]; c = rcB[1];
    //         }
    //     }

    //     // =========================
    //     // 7) Validation finale
    //     // =========================
    //     float finalLen = curLen[0];
    //     if (Math.abs(finalLen - maxLength) > 0.5f) {
    //         System.out.println("[Room] Génération échouée : impossible de placer " + maxLength
    //                 + " pouces sans violer une contrainte. (len=" + finalLen + ")");
    //         return false;
    //     }

    //     this.heatingWire = newWire;
    //     return true;
    // }
public boolean generateAutoHeatingWire(float maxLength) {
    if (membrane == null || membrane.getDimensions() == null) {
        System.out.println("[Room] Impossible de générer le fil : pas de membrane");
        return false;
    }
    if (thermostats == null || thermostats.isEmpty()) {
        System.out.println("[Room] Impossible de générer le fil : aucun thermostat");
        return false;
    }

    final List<Intersection> points = membrane.getDimensions();
    if (points == null || points.isEmpty()) {
        System.out.println("[Room] Impossible de générer : membrane vide");
        return false;
    }
    if (maxLength <= 0) {
        System.out.println("[Room] Longueur max invalide : " + maxLength);
        return false;
    }

    final float spacing = membrane.getSpacing();
    if (spacing <= 0) {
        System.out.println("[Room] Spacing invalide : " + spacing);
        return false;
    }

    // =========================
    // EARLY-EXIT : fil manifestement trop long pour la pièce (saturation)
    // =========================
    int validCount = 0;
    for (Intersection it : points) {
        if (it == null || it.getPosition() == null) continue;
        if (!it.isValid()) continue;
        validCount++;
    }
    if (validCount <= 1) {
        System.out.println("[Room] Génération impossible : pas assez de points valides");
        return false;
    }

    // estimation optimiste : ~1 segment par point (ordre de grandeur), marge 10%
    final float maxPossibleLen = validCount * spacing;
    final float maxAllowedLen = maxPossibleLen * 0.90f;
    if (maxLength > maxAllowedLen) {
        System.out.println("[Room] Génération impossible : fil trop long pour la surface ("
                + maxLength + " > " + maxAllowedLen + ")");
        return false;
    }

    final HeatingWire newWire = new HeatingWire(maxLength);

    // =========================
    // 1) Grille robuste
    // =========================
    float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
    float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;

    for (Intersection it : points) {
        if (it == null || it.getPosition() == null) continue;
        float x = it.getPosition().getX();
        float y = it.getPosition().getY();
        if (x < minX) minX = x;
        if (y < minY) minY = y;
        if (x > maxX) maxX = x;
        if (y > maxY) maxY = y;
    }

    final float fMinX = minX, fMinY = minY, fMaxX = maxX, fMaxY = maxY;
    final int cols = Math.max(1, Math.round((fMaxX - fMinX) / spacing) + 1);
    final int rows = Math.max(1, Math.round((fMaxY - fMinY) / spacing) + 1);
    final Intersection[] grid = new Intersection[rows * cols];

    for (Intersection it : points) {
        if (it == null || it.getPosition() == null) continue;
        int c = Math.round((it.getPosition().getX() - fMinX) / spacing);
        int r = Math.round((it.getPosition().getY() - fMinY) / spacing);
        if (r < 0 || r >= rows || c < 0 || c >= cols) continue;
        int idx = r * cols + c;
        if (grid[idx] == null) grid[idx] = it;
    }

    java.util.function.BiFunction<Integer, Integer, Intersection> getExact = (rr, cc) -> {
        if (rr < 0 || rr >= rows || cc < 0 || cc >= cols) return null;
        return grid[rr * cols + cc];
    };

    java.util.function.BiFunction<Integer, Integer, Intersection> getNear = (rr, cc) -> {
        Intersection it = getExact.apply(rr, cc);
        if (it != null) return it;
        for (int rad = 1; rad <= 2; rad++) {
            for (int dr = -rad; dr <= rad; dr++) {
                for (int dc = -rad; dc <= rad; dc++) {
                    if (dr == 0 && dc == 0) continue;
                    it = getExact.apply(rr + dr, cc + dc);
                    if (it != null) return it;
                }
            }
        }
        return null;
    };

    java.util.function.Function<Intersection, int[]> toCell = (it) -> {
        if (it == null || it.getPosition() == null) return new int[]{-1, -1};
        int cc = Math.round((it.getPosition().getX() - fMinX) / spacing);
        int rr = Math.round((it.getPosition().getY() - fMinY) / spacing);
        if (rr < 0 || rr >= rows || cc < 0 || cc >= cols) return new int[]{-1, -1};
        return new int[]{rr, cc};
    };

    // =========================
    // 2) Départ : Intersection la plus proche du thermostat
    // =========================
    final Thermostat thermo = thermostats.get(0);
    final Position tPos = thermo.getPosition();
    if (tPos == null) {
        System.out.println("[Room] Thermostat sans position");
        return false;
    }

    Intersection start = null;
    float bestD2 = Float.MAX_VALUE;

    for (Intersection it : points) {
        if (it == null || it.getPosition() == null) continue;
        if (!it.isValid()) continue;
        float dx = it.getPosition().getX() - tPos.getX();
        float dy = it.getPosition().getY() - tPos.getY();
        float d2 = dx * dx + dy * dy;
        if (d2 < bestD2) {
            bestD2 = d2;
            start = it;
        }
    }

    if (start == null) {
        System.out.println("[Room] Aucun point membrane valide proche du thermostat");
        return false;
    }

    int[] startRC = toCell.apply(start);
    if (startRC[0] < 0) {
        System.out.println("[Room] Point départ hors grille");
        return false;
    }

    // Départ = cas spécial : on ne bloque pas sur les contraintes “distance”
    if (!start.isValid()) {
        System.out.println("[Room] Point départ invalide (membrane)");
        return false;
    }

    final java.util.HashSet<Intersection> used = new java.util.HashSet<>();
    newWire.getListOfIntersections().add(start);
    used.add(start);

    int r = startRC[0];
    int c = startRC[1];

    // =========================
    // 3) Serpentin : band + shift
    // =========================
    int wallId = thermo.getWallId();

    int bandDr = 0, bandDc = 0;
    int shiftR = 0, shiftC = 0;

    if (wallId == 0) {
        shiftR = +1; shiftC = 0;
        bandDr = 0;  bandDc = +1;
    } else if (wallId == 2) {
        shiftR = -1; shiftC = 0;
        bandDr = 0;  bandDc = +1;
    } else if (wallId == 1) {
        shiftR = 0;  shiftC = -1;
        bandDr = +1; bandDc = 0;
    } else if (wallId == 3) {
        shiftR = 0;  shiftC = +1;
        bandDr = +1; bandDc = 0;
    } else {
        shiftR = +1; shiftC = 0;
        bandDr = 0;  bandDc = +1;
    }

    final int leftDr  = -bandDc;
    final int leftDc  =  bandDr;
    final int rightDr =  bandDc;
    final int rightDc = -bandDr;

    // =========================
    // 4) Ajout + longueur exacte (OPTI 1 + micro optis)
    // =========================
    final float EPS = 1e-3f;
    final float[] curLen = new float[]{0f}; // wrapper mutable

    final int[][] DIRS4 = new int[][]{{+1,0},{-1,0},{0,+1},{0,-1}};

    java.util.function.Function<Intersection, Float> distFromLast = (cand) -> {
        List<Intersection> list = newWire.getListOfIntersections();
        Intersection last = list.get(list.size() - 1);
        float dx = cand.getPosition().getX() - last.getPosition().getX();
        float dy = cand.getPosition().getY() - last.getPosition().getY();
        return (float) Math.sqrt(dx * dx + dy * dy);
    };

    java.util.function.Supplier<Boolean> popLast = () -> {
        List<Intersection> list = newWire.getListOfIntersections();
        if (list.size() <= 1) return false;

        Intersection last = list.get(list.size() - 1);
        Intersection prev = list.get(list.size() - 2);

        if (last != null && last.getPosition() != null && prev != null && prev.getPosition() != null) {
            float dx = last.getPosition().getX() - prev.getPosition().getX();
            float dy = last.getPosition().getY() - prev.getPosition().getY();
            float seg = (float) Math.sqrt(dx * dx + dy * dy);
            curLen[0] -= seg;
            if (curLen[0] < 0) curLen[0] = 0f;
        }

        list.remove(list.size() - 1);
        used.remove(last);
        return true;
    };

    final int LOOKAHEAD_MAX = 10;

    java.util.function.Function<Intersection, Boolean> wouldEnterTrap = (Intersection cand) -> {
        if (cand == null || cand.getPosition() == null || !cand.isValid()) return true;

        List<Intersection> list = newWire.getListOfIntersections();
        Intersection cur = list.get(list.size() - 1);
        if (cur == null || cur.getPosition() == null) return true;

        int[] curRC = toCell.apply(cur);
        int[] candRC = toCell.apply(cand);
        int cr = curRC[0], cc0 = curRC[1];
        int r0 = candRC[0], c0 = candRC[1];
        if (r0 < 0 || c0 < 0) return true;

        list.add(cand);

        class ExitScan { int count; int nr; int nc; }

        java.util.function.Function<int[], ExitScan> scanExcludingPrev = (int[] state) -> {
            int rr = state[0], cc = state[1], pr = state[2], pc = state[3];
            ExitScan res = new ExitScan();
            for (int[] d : DIRS4) {
                int nr = rr + d[0];
                int nc = cc + d[1];
                if (nr == pr && nc == pc) continue;

                Intersection n = getNear.apply(nr, nc);
                if (n == null || n.getPosition() == null) continue;
                if (!n.isValid()) continue;
                if (used.contains(n)) continue;
                if (!isWirePointRespectingConstraints(newWire, n, false)) continue;

                res.count++;
                if (res.count == 1) { res.nr = nr; res.nc = nc; }
                if (res.count >= 2) break;
            }
            return res;
        };

        ExitScan s0 = scanExcludingPrev.apply(new int[]{r0, c0, cr, cc0});
        if (s0.count == 0) { list.remove(list.size() - 1); return true; }
        if (s0.count >= 2) { list.remove(list.size() - 1); return false; }

        int atR = r0, atC = c0;
        int nextR = s0.nr, nextC = s0.nc;

        for (int step = 0; step < LOOKAHEAD_MAX; step++) {
            ExitScan s = scanExcludingPrev.apply(new int[]{nextR, nextC, atR, atC});

            if (s.count == 0) { list.remove(list.size() - 1); return true; }
            if (s.count >= 2) { list.remove(list.size() - 1); return false; }

            atR = nextR; atC = nextC;
            nextR = s.nr; nextC = s.nc;
        }

        list.remove(list.size() - 1);
        return false;
    };

    java.util.function.Function<Intersection, Integer> freeDegree = (Intersection base) -> {
        if (base == null || base.getPosition() == null) return 0;
        int[] rcB = toCell.apply(base);
        int br = rcB[0], bc = rcB[1];
        if (br < 0) return 0;

        int deg = 0;
        for (int[] d : DIRS4) {
            Intersection n = getNear.apply(br + d[0], bc + d[1]);
            if (n == null || n.getPosition() == null) continue;
            if (!n.isValid()) continue;
            if (used.contains(n)) continue;
            if (!isWirePointRespectingConstraints(newWire, n, false)) continue;
            deg++;
        }
        return deg;
    };

    java.util.function.BiFunction<Intersection, Intersection, Integer> exitsExcludingPrev =
            (Intersection at, Intersection prev) -> {
                if (at == null || at.getPosition() == null || !at.isValid()) return 0;
                int[] a = toCell.apply(at);
                if (a[0] < 0) return 0;
                int[] p = (prev == null) ? new int[]{-999, -999} : toCell.apply(prev);

                int exits = 0;
                for (int[] d : DIRS4) {
                    int nr = a[0] + d[0];
                    int nc = a[1] + d[1];
                    if (nr == p[0] && nc == p[1]) continue;

                    Intersection n = getNear.apply(nr, nc);
                    if (n == null || n.getPosition() == null) continue;
                    if (!n.isValid()) continue;
                    if (used.contains(n)) continue;
                    if (!isWirePointRespectingConstraints(newWire, n, false)) continue;

                    exits++;
                }
                return exits;
            };

    java.util.function.Function<Intersection, Boolean> tryAdd = (cand) -> {
        if (cand == null || cand.getPosition() == null) return false;
        if (!cand.isValid()) return false;
        if (used.contains(cand)) return false;
        if (!isWirePointRespectingConstraints(newWire, cand, false)) return false;

        float remainLen = maxLength - curLen[0];

        if (remainLen > spacing * 2.0f) {
            List<Intersection> list = newWire.getListOfIntersections();
            Intersection prev = list.get(list.size() - 1);
            int exits = exitsExcludingPrev.apply(cand, prev);
            if (exits == 0) return false;
        }

        if (remainLen > spacing * 3f && wouldEnterTrap.apply(cand)) {
            return false;
        }

        float seg = distFromLast.apply(cand);

        if (curLen[0] + seg > maxLength + EPS) {
            float remain = maxLength - curLen[0];
            if (remain <= EPS) return true;

            List<Intersection> list = newWire.getListOfIntersections();
            Intersection last = list.get(list.size() - 1);

            float lx = last.getPosition().getX();
            float ly = last.getPosition().getY();
            float nx = cand.getPosition().getX();
            float ny = cand.getPosition().getY();

            float px = lx, py = ly;
            if (Math.abs(nx - lx) >= Math.abs(ny - ly)) {
                float sign = (nx > lx) ? 1f : -1f;
                px = lx + sign * remain;
                py = ly;
            } else {
                float sign = (ny > ly) ? 1f : -1f;
                px = lx;
                py = ly + sign * remain;
            }

            Intersection partial = new Intersection(new Position(px, py));
            if (!isWirePointRespectingConstraints(newWire, partial, false)) return false;

            list.add(partial);
            curLen[0] += remain;
            return true;
        }

        newWire.getListOfIntersections().add(cand);
        used.add(cand);
        curLen[0] += seg;
        return false;
    };

    // =========================
    // 5) Serpentin + backtrack limité
    // =========================
    class Turn { int index, r, c; Turn(int i, int rr, int cc){ index=i; r=rr; c=cc; } }
    java.util.ArrayDeque<Turn> turnStack = new java.util.ArrayDeque<>();

    final int MAX_BACKSTEPS = 20;
    int backSteps = 0;

    Intersection firstShift = getNear.apply(r + shiftR, c + shiftC);
    if (firstShift != null && firstShift.getPosition() != null && firstShift.isValid()
            && !used.contains(firstShift)
            && isWirePointRespectingConstraints(newWire, firstShift, false)) {
        Boolean done = tryAdd.apply(firstShift);
        if (done) { this.heatingWire = newWire; return true; }
        int[] rc = toCell.apply(firstShift);
        r = rc[0]; c = rc[1];
        backSteps = 0;
    }

    boolean forward = true;
    int safety = rows * cols * 30;
    boolean serpentinStopped = false;

    int lastMoveDr = 999, lastMoveDc = 999;
    // Quand le fil est trop long / qu'on arrive en bout de course, on évite de tourner trop longtemps.
    int stuckAttempts = 0;

    while (safety-- > 0) {
        // si on a utilisé quasiment tous les points valides, inutile d’insister longtemps
        if (used.size() >= validCount - 2) {
            serpentinStopped = true;
            break;
        }

        // Si on tourne en rond alors qu'il reste encore beaucoup de longueur à placer,
        // on coupe court pour éviter les 10-15 secondes de "fin de génération" inutile.
        float remainingLenGlobal = maxLength - curLen[0];
        if (remainingLenGlobal > spacing * 30f && stuckAttempts > 200) {
            serpentinStopped = true;
            break;
        }

        int dr = bandDr, dc = bandDc;
        if (!forward) { dr = -dr; dc = -dc; }

        Intersection downTowardThermo = getNear.apply(r - shiftR, c - shiftC);
        if (downTowardThermo != null && downTowardThermo.getPosition() != null && downTowardThermo.isValid()
                && !used.contains(downTowardThermo)
                && isWirePointRespectingConstraints(newWire, downTowardThermo, false)) {

            int deg = freeDegree.apply(downTowardThermo);
            int mvDr = -shiftR, mvDc = -shiftC;
            boolean immediateReverse = (mvDr == -lastMoveDr && mvDc == -lastMoveDc);

            if (deg >= 2 && !immediateReverse) {
                Boolean done = tryAdd.apply(downTowardThermo);
                if (done) { this.heatingWire = newWire; return true; }
                int[] rc = toCell.apply(downTowardThermo);
                r = rc[0]; c = rc[1];
                lastMoveDr = mvDr; lastMoveDc = mvDc;
                turnStack.clear();
                backSteps = 0;
                stuckAttempts = 0;
                continue;
            }
        }

        Intersection canShiftHere = getNear.apply(r + shiftR, c + shiftC);
        if (canShiftHere != null && canShiftHere.getPosition() != null && canShiftHere.isValid()
                && !used.contains(canShiftHere)
                && isWirePointRespectingConstraints(newWire, canShiftHere, false)) {
            turnStack.push(new Turn(newWire.getListOfIntersections().size() - 1, r, c));
        }

        Intersection next = getNear.apply(r + dr, c + dc);
        if (next != null && next.getPosition() != null && next.isValid()
                && !used.contains(next)
                && isWirePointRespectingConstraints(newWire, next, false)) {
            Boolean done = tryAdd.apply(next);
            if (done) { this.heatingWire = newWire; return true; }
            int[] rc = toCell.apply(next);
            r = rc[0]; c = rc[1];
            lastMoveDr = dr; lastMoveDc = dc;
            backSteps = 0;
            stuckAttempts = 0;
            continue;
        }

        Intersection detourL = getNear.apply(r + leftDr, c + leftDc);
        if (detourL != null && detourL.getPosition() != null && detourL.isValid()
                && !used.contains(detourL)
                && isWirePointRespectingConstraints(newWire, detourL, false)) {
            int mvDr = leftDr, mvDc = leftDc;
            boolean immediateReverse = (mvDr == -lastMoveDr && mvDc == -lastMoveDc);
            if (!immediateReverse) {
                Boolean done = tryAdd.apply(detourL);
                if (done) { this.heatingWire = newWire; return true; }
                int[] rc = toCell.apply(detourL);
                r = rc[0]; c = rc[1];
                lastMoveDr = mvDr; lastMoveDc = mvDc;
                backSteps = 0;
                stuckAttempts = 0;
                continue;
            }
        }

        Intersection detourR = getNear.apply(r + rightDr, c + rightDc);
        if (detourR != null && detourR.getPosition() != null && detourR.isValid()
                && !used.contains(detourR)
                && isWirePointRespectingConstraints(newWire, detourR, false)) {
            int mvDr = rightDr, mvDc = rightDc;
            boolean immediateReverse = (mvDr == -lastMoveDr && mvDc == -lastMoveDc);
            if (!immediateReverse) {
                Boolean done = tryAdd.apply(detourR);
                if (done) { this.heatingWire = newWire; return true; }
                int[] rc = toCell.apply(detourR);
                r = rc[0]; c = rc[1];
                lastMoveDr = mvDr; lastMoveDc = mvDc;
                backSteps = 0;
                stuckAttempts = 0;
                continue;
            }
        }

        Intersection backInBand = getNear.apply(r - dr, c - dc);
        if (backInBand != null && backInBand.getPosition() != null && backInBand.isValid()
                && !used.contains(backInBand)
                && isWirePointRespectingConstraints(newWire, backInBand, false)) {

            int deg = freeDegree.apply(backInBand);
            int mvDr = -dr, mvDc = -dc;
            boolean immediateReverse = (mvDr == -lastMoveDr && mvDc == -lastMoveDc);

            if (deg >= 1 && !immediateReverse) {
                forward = !forward;
                Boolean done = tryAdd.apply(backInBand);
                if (done) { this.heatingWire = newWire; return true; }
                int[] rc = toCell.apply(backInBand);
                r = rc[0]; c = rc[1];
                lastMoveDr = mvDr; lastMoveDc = mvDc;
                backSteps = 0;
                stuckAttempts = 0;
                continue;
            }
        }

        Intersection shift = getNear.apply(r + shiftR, c + shiftC);
        boolean shiftOk = shift != null && shift.getPosition() != null && shift.isValid()
                && !used.contains(shift)
                && isWirePointRespectingConstraints(newWire, shift, false);

        if (!shiftOk) {
            boolean found = false;
            while (!turnStack.isEmpty()) {
                Turn t = turnStack.pop();

                while (newWire.getListOfIntersections().size() - 1 > t.index) {
                    if (!popLast.get()) break;
                }

                r = t.r; c = t.c;

                shift = getNear.apply(r + shiftR, c + shiftC);
                shiftOk = shift != null && shift.getPosition() != null && shift.isValid()
                        && !used.contains(shift)
                        && isWirePointRespectingConstraints(newWire, shift, false);

                if (shiftOk) { found = true; break; }
            }

            if (!found) {
                // Bloqué : on augmente un compteur "stuck" pour pouvoir couper court
                // si le fil est vraiment trop long / impossible à caser.
                stuckAttempts++;

                // Si on est complètement en bout de course (plus aucune sortie) et qu'il reste
                // encore beaucoup de longueur, inutile de backtracker longtemps.
                Intersection tail = newWire.getListOfIntersections().get(newWire.getListOfIntersections().size() - 1);
                int degTail = freeDegree.apply(tail);
                float remaining = maxLength - curLen[0];
                if (degTail == 0 && remaining > spacing * 10f) {
                    serpentinStopped = true;
                    break;
                }

                if (backSteps < MAX_BACKSTEPS) {
                    if (popLast.get()) {
                        Intersection back = newWire.getListOfIntersections()
                                .get(newWire.getListOfIntersections().size() - 1);
                        int[] rcBack = toCell.apply(back);
                        r = rcBack[0]; c = rcBack[1];
                        lastMoveDr = 999; lastMoveDc = 999;
                        backSteps++;
                        continue;
                    }
                }
                serpentinStopped = true;
                break;
            }
        }

        Boolean done = tryAdd.apply(shift);
        if (done) { this.heatingWire = newWire; return true; }
        int[] rc = toCell.apply(shift);
        r = rc[0]; c = rc[1];

        lastMoveDr = shiftR; lastMoveDc = shiftC;
        forward = !forward;
        turnStack.clear();
        backSteps = 0;
        stuckAttempts = 0;
    }

    // =========================
    // 6) Phase 2 : retour vers thermostat + poches
    // =========================
    if (serpentinStopped) {
        int pocketSafety = rows * cols * 12;

        while (pocketSafety-- > 0) {
            // si saturé, on sort vite
            if (used.size() >= validCount - 2) break;

            Intersection cur = newWire.getListOfIntersections()
                    .get(newWire.getListOfIntersections().size() - 1);
            if (cur == null || cur.getPosition() == null) break;

            int[] rcCur = toCell.apply(cur);
            int cr = rcCur[0], ccCur = rcCur[1];
            if (cr < 0) break;

            Intersection best = null;
            float bestDist2 = Float.MAX_VALUE;

            for (int[] d : DIRS4) {
                int nr = cr + d[0];
                int nc = ccCur + d[1];
                if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) continue;

                Intersection cand = getNear.apply(nr, nc);
                if (cand == null || cand.getPosition() == null) continue;
                if (!cand.isValid()) continue;
                if (used.contains(cand)) continue;
                if (!isWirePointRespectingConstraints(newWire, cand, false)) continue;

                float remainLen = maxLength - curLen[0];

                int exits = exitsExcludingPrev.apply(cand, cur);
                if (remainLen > spacing * 2.0f && exits == 0) continue;

                if (remainLen > spacing * 3f && wouldEnterTrap.apply(cand)) continue;

                float dx = cand.getPosition().getX() - tPos.getX();
                float dy = cand.getPosition().getY() - tPos.getY();
                float dist2 = dx * dx + dy * dy;

                // IMPORTANT: on prend simplement l'intersection la plus proche du thermostat.
                if (dist2 < bestDist2) {
                    bestDist2 = dist2;
                    best = cand;
                }
            }

            if (best == null) break;

            Boolean done = tryAdd.apply(best);
            if (done) { this.heatingWire = newWire; return true; }

            int[] rcB = toCell.apply(best);
            r = rcB[0]; c = rcB[1];
        }
    }

    // =========================
    // 7) Validation finale
    // =========================
    float finalLen = curLen[0];
    if (Math.abs(finalLen - maxLength) > 0.5f) {
        System.out.println("[Room] Génération échouée : impossible de placer " + maxLength
                + " pouces sans violer une contrainte. (len=" + finalLen + ")");
        return false;
    }

    this.heatingWire = newWire;
    return true;
}




    /**
     * Retourne true si le segment [a, b] passe sur un obstacle (meuble, objet, élément).
     * On échantillonne quelques points intermédiaires pour couvrir le cas
     * d’un meuble en plein milieu de la pièce.
     */
    private boolean segmentCrossesObstacle(Position a, Position b) {
        if (a == null || b == null) return false;

        int samples = 5; // plus de samples = plus précis
        for (int i = 0; i <= samples; i++) {
            float t = (float) i / (float) samples;
            float x = a.getX() + t * (b.getX() - a.getX());
            float y = a.getY() + t * (b.getY() - a.getY());

            if (isPointOnObstacle(new Position(x, y))) {
                return true;
            }
        }
        return false;
    }


    public void autoRegenerateHeatingWireIfPossible() {
        // En mode édition manuelle, ne pas régénérer automatiquement
        if (manualWireEditMode) {
            System.out.println("[Room] autoRegenerateHeatingWireIfPossible : MODE MANUEL ACTIF, régénération ignorée");
            return;
        }
        
        // Pas de fil configuré → rien à faire
        if (heatingWire == null) {
            System.out.println("[Room] autoRegenerateHeatingWireIfPossible : pas de fil configuré, régénération ignorée");
            return;
        }

        // Pas de membrane → impossible de régénérer
        if (membrane == null || membrane.getDimensions() == null || membrane.getDimensions().isEmpty()) {
            System.out.println("[Room] autoRegenerateHeatingWireIfPossible : pas de membrane, régénération ignorée");
            return;
        }

        // Sans thermostat → on ne régène pas
        if (thermostats == null || thermostats.isEmpty()) {
            System.out.println("[Room] autoRegenerateHeatingWireIfPossible : aucun thermostat, régénération ignorée");
            return;
        }

        // Vérifier si le fil existant viole les contraintes de distance avec les meubles/murs
        if (heatingWireViolatesConstraints()) {
            System.out.println("[Room] autoRegenerateHeatingWireIfPossible : fil viole les contraintes, régénération nécessaire");
            float maxLength = heatingWire.getLength();
            float spacing = membrane.getSpacing();
            generateMembrane(spacing);
            boolean ok = generateAutoHeatingWire(maxLength);
            if (!ok) {
                System.out.println("[Room] autoRegenerateHeatingWireIfPossible : échec de la régénération automatique");
            } else {
                System.out.println("[Room] autoRegenerateHeatingWireIfPossible : régénération réussie");
            }
        } else {
            System.out.println("[Room] autoRegenerateHeatingWireIfPossible : fil OK, pas de régénération nécessaire");
        }
    }

    /**
     * Vérifie si le fil chauffant existant viole les contraintes de distance
     * (3 pouces des murs/meubles sans drain, 6-10 pouces des drains, etc.)
     * @return true si le fil viole les contraintes et doit être régénéré
     */
    private boolean heatingWireViolatesConstraints() {
        if (heatingWire == null || heatingWire.getListOfIntersections() == null) {
            return false;
        }

        List<Intersection> wirePath = heatingWire.getListOfIntersections();
        if (wirePath.isEmpty()) {
            return false;
        }

        // Vérifier chaque point du fil
        for (Intersection intersection : wirePath) {
            if (intersection == null || intersection.getPosition() == null) {
                continue;
            }

            Position pos = intersection.getPosition();

            // Vérifier la distance aux éléments chauffants
            if (isTooCloseToHeatingElements(pos)) {
                System.out.println("[Room] Fil trop proche d'un élément chauffant en (" + pos.getX() + ", " + pos.getY() + ")");
                return true;
            }

            // Vérifier la distance aux drains
            if (isTooCloseToDrains(pos)) {
                System.out.println("[Room] Fil trop proche d'un drain en (" + pos.getX() + ", " + pos.getY() + ")");
                return true;
            }

            // Vérifier la distance aux murs et meubles sans drain
            if (isTooCloseToWallsOrFurniture(pos)) {
                System.out.println("[Room] Fil trop proche d'un mur ou meuble sans drain en (" + pos.getX() + ", " + pos.getY() + ")");
                return true;
            }
        }

        return false;
    }

    public void setManualWireEditMode(boolean enabled) {
        this.manualWireEditMode = enabled;
        System.out.println("[Room] Mode édition manuelle du fil : " + (enabled ? "ACTIVÉ" : "DÉSACTIVÉ"));
    }
    
    public boolean isManualWireEditMode() {
        return manualWireEditMode;
    }

    private String lastHeatingWireEditError = null;

    public String getLastHeatingWireEditError() {
        return lastHeatingWireEditError;
    }

    private void setHeatingWireEditError(String msg) {
        lastHeatingWireEditError = msg;
    }

    public boolean appendHeatingWireIntersectionBool(int intersectionId) {
        setHeatingWireEditError(null);

        if (membrane == null || membrane.getDimensions() == null) {
            setHeatingWireEditError("Pas de membrane.");
            return false;
        }
        if (heatingWire == null) {
            setHeatingWireEditError("Aucun fil chauffant initialisé.");
            return false;
        }

        Intersection target = null;
        for (Intersection inter : membrane.getDimensions()) {
            if (inter != null && inter.getId() == intersectionId) {
                target = inter;
                break;
            }
        }
        if (target == null) {
            setHeatingWireEditError("Intersection introuvable.");
            return false;
        }

        if (!target.isValid()) {
            setHeatingWireEditError("Zone interdite : fil interdit ici.");
            return false;
        }

        List<Intersection> path = heatingWire.getListOfIntersections();

        // Premier point : thermostat
        if (path.isEmpty()) {
            if (!isIntersectionOnThermostat(target)) {
                setHeatingWireEditError("Le premier point doit être sur le thermostat.");
                return false;
            }
            heatingWire.addIntersection(target);
            return true;
        }

        Intersection last = path.get(path.size() - 1);
        if (last != null && last.getId() == target.getId()) {
            return true;
        }

        float spacing = membrane.getSpacing();
        Position origin = membrane.getOrigin();
        if (origin == null) origin = new Position(0, 0);

        Map<String, Intersection> grid = new HashMap<>();
        for (Intersection inter : membrane.getDimensions()) {
            if (inter == null || inter.getPosition() == null) continue;
            float x = inter.getPosition().getX();
            float y = inter.getPosition().getY();
            int col = Math.round((x - origin.getX()) / spacing);
            int row = Math.round((y - origin.getY()) / spacing);
            grid.put(row + ":" + col, inter);
        }

        Position lp = last.getPosition();
        Position tp = target.getPosition();
        int lastCol = Math.round((lp.getX() - origin.getX()) / spacing);
        int lastRow = Math.round((lp.getY() - origin.getY()) / spacing);
        int targetCol = Math.round((tp.getX() - origin.getX()) / spacing);
        int targetRow = Math.round((tp.getY() - origin.getY()) / spacing);

        int dRow = targetRow - lastRow;
        int dCol = targetCol - lastCol;
        int manhattan = Math.abs(dRow) + Math.abs(dCol);

        // Cas 1 : adjacent
        if (manhattan == 1) {
            if (!isWirePointRespectingConstraints(heatingWire, target, false)) {
                setHeatingWireEditError("Chemin invalide : contrainte non respectée.");
                return false;
            }
            if (wouldExceedWireLength(heatingWire, target)) {
                setHeatingWireEditError("Chemin invalide : dépasse la longueur du fil.");
                return false;
            }
            heatingWire.addIntersection(target);
            return true;
        }

        // Cas 2 : même ligne/colonne -> remplissage intermédiaire
        if (dRow == 0 || dCol == 0) {
            int stepRow = Integer.signum(dRow);
            int stepCol = Integer.signum(dCol);

            int curRow = lastRow;
            int curCol = lastCol;

            while (curRow != targetRow || curCol != targetCol) {
                curRow += stepRow;
                curCol += stepCol;

                Intersection mid = grid.get(curRow + ":" + curCol);
                if (mid == null || mid.getPosition() == null) {
                    setHeatingWireEditError("Chemin invalide : intersection intermédiaire manquante.");
                    return false;
                }
                if (!mid.isValid()) {
                    setHeatingWireEditError("Chemin invalide : zone interdite.");
                    return false;
                }
                if (!isWirePointRespectingConstraints(heatingWire, mid, false)) {
                    setHeatingWireEditError("Chemin invalide : contrainte non respectée (intermédiaire).");
                    return false;
                }
                if (wouldExceedWireLength(heatingWire, mid)) {
                    setHeatingWireEditError("Chemin invalide : dépasse la longueur du fil.");
                    return false;
                }
                heatingWire.addIntersection(mid);
            }
            return true;
        }

        // Cas 3 : non rectiligne
        setHeatingWireEditError("Chemin invalide : mouvement diagonal / en L non autorisé.");
        return false;
    }

    public boolean truncateHeatingWireAt(int intersectionId) {
        setHeatingWireEditError(null);

        if (heatingWire == null || heatingWire.getListOfIntersections() == null) {
            setHeatingWireEditError("Aucun fil à tronquer.");
            return false;
        }

        List<Intersection> path = heatingWire.getListOfIntersections();
        int idx = -1;
        for (int i = 0; i < path.size(); i++) {
            Intersection it = path.get(i);
            if (it != null && it.getId() == intersectionId) {
                idx = i;
                break;
            }
        }
        if (idx < 0) return false;

        while (path.size() > idx + 1) {
            path.remove(path.size() - 1);
        }
        return true;
    }

    public boolean regenerateHeatingWireFromIntersection(
            int anchorIntersectionId,
            Direction forcedDirection
    ) {
        if (heatingWire == null || heatingWire.getListOfIntersections() == null) {
            setHeatingWireEditError("Aucun fil à modifier.");
            return false;
        }

        // 🔹 Backup COMPLET
        List<Intersection> backup = new ArrayList<>(heatingWire.getListOfIntersections());

        // 🔹 1. Tronquer
        boolean truncated = truncateHeatingWireAt(anchorIntersectionId);
        if (!truncated) {
            heatingWire.setIntersections(backup);
            setHeatingWireEditError("Impossible de tronquer le fil.");
            return false;
        }

        Intersection anchor = heatingWire.getListOfIntersections()
                .get(heatingWire.getListOfIntersections().size() - 1);

        // 🔹 2. Calcul du premier pas forcé
        Intersection next = findNeighborIntersection(anchor, forcedDirection);
        if (next == null) {
            heatingWire.setIntersections(backup);
            setHeatingWireEditError("Direction invalide depuis ce point.");
            return false;
        }

        if (!isWirePointRespectingConstraints(heatingWire, next, false)
                || wouldExceedWireLength(heatingWire, next)) {
            heatingWire.setIntersections(backup);
            setHeatingWireEditError("Chemin invalide dans cette direction.");
            return false;
        }

        heatingWire.addIntersection(next);

        // 🔹 3. Relancer la génération automatique
        boolean ok = continueAutoHeatingWireFrom(next);

        if (!ok) {
            heatingWire.setIntersections(backup);
            setHeatingWireEditError("Impossible de compléter le fil depuis ce point.");
            return false;
        }

        return true;
    }

    public boolean regenerateHeatingWireFromDrag(int anchorIntersectionId,
                                             int targetIntersectionId) {
        setHeatingWireEditError(null);

        if (heatingWire == null || heatingWire.getListOfIntersections() == null) {
            setHeatingWireEditError("Aucun fil chauffant à modifier.");
            return false;
        }

        // 🔒 BACKUP COMPLET (rollback)
        List<Intersection> backup = new ArrayList<>(heatingWire.getListOfIntersections());

        // 1) Tronquer au point d’ancrage
        boolean truncated = truncateHeatingWireAt(anchorIntersectionId);
        if (!truncated) {
            heatingWire.setIntersections(backup);
            setHeatingWireEditError("Impossible de tronquer le fil.");
            return false;
        }

        // 2) Ajouter la cible comme PREMIER PAS forcé
        boolean appended = appendHeatingWireIntersectionBool(targetIntersectionId);
        if (!appended) {
            heatingWire.setIntersections(backup);
            return false; // message déjà posé
        }

        // 3) Continuer la génération automatique
        Intersection last = heatingWire.getListOfIntersections()
                .get(heatingWire.getListOfIntersections().size() - 1);

        boolean continued = continueAutoHeatingWireFrom(last);
        if (!continued) {
            heatingWire.setIntersections(backup);
            setHeatingWireEditError("Impossible de compléter le fil depuis ce point.");
            return false;
        }

        return true;
    }
private boolean continueAutoHeatingWireFrom(Intersection start) {
    setHeatingWireEditError(null);

    if (membrane == null || membrane.getDimensions() == null || membrane.getDimensions().isEmpty()) {
        setHeatingWireEditError("Impossible : membrane absente.");
        return false;
    }
    if (heatingWire == null || heatingWire.getListOfIntersections() == null || heatingWire.getListOfIntersections().isEmpty()) {
        setHeatingWireEditError("Impossible : aucun fil existant.");
        return false;
    }
    if (start == null || start.getPosition() == null) {
        setHeatingWireEditError("Impossible : point de départ invalide.");
        return false;
    }

    final float spacing = membrane.getSpacing();
    if (spacing <= 0) {
        setHeatingWireEditError("Impossible : espacement membrane invalide.");
        return false;
    }

    // Thermostat de référence (le plus proche du start)
    Thermostat thermo = null;
    float bestD2 = Float.MAX_VALUE;
    for (Thermostat t : thermostats) {
        if (t == null || t.getPosition() == null) continue;
        float dx = t.getPosition().getX() - start.getPosition().getX();
        float dy = t.getPosition().getY() - start.getPosition().getY();
        float d2 = dx * dx + dy * dy;
        if (d2 < bestD2) {
            bestD2 = d2;
            thermo = t;
        }
    }
    if (thermo == null || thermo.getPosition() == null) {
        setHeatingWireEditError("Impossible : aucun thermostat valide.");
        return false;
    }
    final Position thermoPos = thermo.getPosition();

    // Grid lookup rapide (row:col) comme dans appendHeatingWireIntersection(...)
    List<Intersection> points = membrane.getDimensions();
    Position tmpOrigin = membrane.getOrigin();
    if (tmpOrigin == null) tmpOrigin = new Position(0, 0);
    final Position origin = tmpOrigin;

    final Map<String, Intersection> grid = new HashMap<>();
    for (Intersection it : points) {
        if (it == null || it.getPosition() == null) continue;
        int c = Math.round((it.getPosition().getX() - origin.getX()) / spacing);
        int r = Math.round((it.getPosition().getY() - origin.getY()) / spacing);
        grid.put(r + ":" + c, it);
    }

    // Etat actuel
    List<Intersection> path = heatingWire.getListOfIntersections();

    // S'assurer que "start" correspond bien au dernier point du fil (sinon on se replace)
    if (path.get(path.size() - 1).getId() != start.getId()) {
        // on tente de retrouver "start" dans le path
        int idx = -1;
        for (int i = 0; i < path.size(); i++) {
            if (path.get(i) != null && path.get(i).getId() == start.getId()) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            setHeatingWireEditError("Point de départ introuvable dans le fil.");
            return false;
        }
        // tronque jusqu'à start
        while (path.size() > idx + 1) path.remove(path.size() - 1);
    }

    // Used set
    final Set<Intersection> used = new HashSet<>();
    for (Intersection it : path) if (it != null) used.add(it);

    // Longueur actuelle
    float curLen = computeWirePathLength(heatingWire);
    final float targetLen = heatingWire.getLength();
    final float EPS = 1e-3f;

    // Backtracking léger (limité)
    final int MAX_BACKTRACK = 20;
    final Deque<List<Intersection>> history = new ArrayDeque<>();
    final Deque<Float> historyLen = new ArrayDeque<>();
    final Deque<Set<Integer>> triedAtDepth = new ArrayDeque<>(); // pour éviter de retenter le même choix

    // Helpers


    java.util.function.Function<Intersection, int[]> toCell = (Intersection it) -> {
        if (it == null || it.getPosition() == null) return new int[]{-1, -1};
        int c = Math.round((it.getPosition().getX() - origin.getX()) / spacing);
        int r = Math.round((it.getPosition().getY() - origin.getY()) / spacing);
        return new int[]{r, c};
    };

    java.util.function.BiFunction<Integer, Integer, Intersection> atRC = (r, c) -> grid.get(r + ":" + c);

    java.util.function.Function<Intersection, Float> dist2ToThermo = (Intersection it) -> {
        float dx = it.getPosition().getX() - thermoPos.getX();
        float dy = it.getPosition().getY() - thermoPos.getY();
        return dx * dx + dy * dy;
    };

    final int[][] DIRS4 = new int[][]{{+1,0},{-1,0},{0,+1},{0,-1}};

    while (curLen + EPS < targetLen) {
        Intersection last = path.get(path.size() - 1);

        // tolérance : si il reste moins qu’un "pas", on stoppe proprement (pas d’entre-deux)
        float remain = targetLen - curLen;
        if (remain <= spacing * 0.51f) {
            // On considère OK uniquement si on est très proche
            if (remain <= spacing * 0.51f) return true;
            setHeatingWireEditError("Fil incomplet : longueur restante trop petite.");
            return false;
        }

        int[] rc = toCell.apply(last);
        if (rc[0] < 0) {
            setHeatingWireEditError("Point hors grille.");
            return false;
        }

        // Candidates (valides, non utilisées, respect contraintes, ne dépasse pas longueur)
        List<Intersection> cands = new ArrayList<>(4);
        for (int[] d : DIRS4) {
            Intersection n = atRC.apply(rc[0] + d[0], rc[1] + d[1]);
            if (n == null || n.getPosition() == null) continue;
            if (!n.isValid()) continue;
            if (used.contains(n)) continue;
            if (!isWirePointRespectingConstraints(heatingWire, n, false)) continue;
            if (wouldExceedWireLength(heatingWire, n)) continue;
            cands.add(n);
        }

        // Fil bloqué -> petit backtracking limité
        if (cands.isEmpty()) {
            if (history.isEmpty() || history.size() > MAX_BACKTRACK) {
                setHeatingWireEditError("Chemin invalide : fil coincé (trop de fil restant).");
                return false;
            }

            // restore snapshot
            List<Intersection> prevPath = history.removeLast();
            Float prevLen = historyLen.removeLast();
            Set<Integer> prevTried = triedAtDepth.removeLast();

            // restaure path + used + longueur
            heatingWire.setIntersections(new ArrayList<>(prevPath));
            path = heatingWire.getListOfIntersections();

            used.clear();
            for (Intersection it : path) if (it != null) used.add(it);

            curLen = prevLen;

            // marquer le dernier choix comme tenté (pour éviter boucle)
            // (on garde prevTried en haut de pile via triedAtDepth)
            triedAtDepth.addLast(prevTried);

            continue;
        }

        // Trier : on prend “l’intersection la plus proche du thermostat” en priorité
        cands.sort((a, b) -> Float.compare(dist2ToThermo.apply(a), dist2ToThermo.apply(b)));

        // Eviter de retenter toujours le même choix à profondeur identique
        Set<Integer> tried = triedAtDepth.isEmpty() ? null : triedAtDepth.peekLast();
        Intersection chosen = null;
        for (Intersection cand : cands) {
            if (tried != null && tried.contains(cand.getId())) continue;
            chosen = cand;
            break;
        }
        if (chosen == null) {
            // tous déjà tentés -> on backtrack
            if (history.isEmpty() || history.size() > MAX_BACKTRACK) {
                setHeatingWireEditError("Chemin invalide : fil coincé (trop de fil restant).");
                return false;
            }
            List<Intersection> prevPath = history.removeLast();
            Float prevLen = historyLen.removeLast();
            triedAtDepth.removeLast();

            heatingWire.setIntersections(new ArrayList<>(prevPath));
            path = heatingWire.getListOfIntersections();

            used.clear();
            for (Intersection it : path) if (it != null) used.add(it);

            curLen = prevLen;
            continue;
        }

        // snapshot avant d'ajouter (pour rollback)
        history.addLast(new ArrayList<>(path));
        historyLen.addLast(curLen);
        Set<Integer> newTried = new HashSet<>();
        if (!triedAtDepth.isEmpty()) {
            // on repart sur un set fresh à ce niveau
        }
        triedAtDepth.addLast(newTried);
        triedAtDepth.peekLast().add(chosen.getId());

        // Ajout
        float dx = chosen.getPosition().getX() - last.getPosition().getX();
        float dy = chosen.getPosition().getY() - last.getPosition().getY();
        float seg = (float) Math.sqrt(dx * dx + dy * dy);

        path.add(chosen);
        used.add(chosen);
        curLen += seg;
    }

    return Math.abs(targetLen - curLen) <= spacing * 0.51f;
}

private Intersection findNeighborIntersection(Intersection from, Direction dir) {
    if (from == null || from.getPosition() == null) return null;
    if (membrane == null || membrane.getDimensions() == null) return null;

    final float spacing = membrane.getSpacing();
    if (spacing <= 0) return null;

    // origine cohérente avec ta grille (celle utilisée ailleurs)
    final Position origin = (membrane.getOrigin() != null)
            ? membrane.getOrigin()
            : new Position(0, 0);

    // construit un lookup rapide
    final Map<String, Intersection> grid = new HashMap<>();
    for (Intersection it : membrane.getDimensions()) {
        if (it == null || it.getPosition() == null) continue;
        int c = Math.round((it.getPosition().getX() - origin.getX()) / spacing);
        int r = Math.round((it.getPosition().getY() - origin.getY()) / spacing);
        grid.put(r + ":" + c, it);
    }

    int c0 = Math.round((from.getPosition().getX() - origin.getX()) / spacing);
    int r0 = Math.round((from.getPosition().getY() - origin.getY()) / spacing);

    int dr = 0, dc = 0;
    switch (dir) {
        case UP:    dr = +1; dc = 0;  break;
        case DOWN:  dr = -1; dc = 0;  break;
        case LEFT:  dr = 0;  dc = -1; break;
        case RIGHT: dr = 0;  dc = +1; break;
    }

    return grid.get((r0 + dr) + ":" + (c0 + dc));
}
public boolean regenerateHeatingWireFromTurn(int anchorIntersectionId, Direction forcedDirection) {
    setHeatingWireEditError(null);

    if (heatingWire == null || heatingWire.getListOfIntersections() == null || heatingWire.getListOfIntersections().isEmpty()) {
        setHeatingWireEditError("Aucun fil chauffant à modifier.");
        return false;
    }

    // Backup (rollback)
    final List<Intersection> backup = new ArrayList<>(heatingWire.getListOfIntersections());

    // 1) Tronquer au point d’ancrage
    if (!truncateHeatingWireAt(anchorIntersectionId)) {
        heatingWire.setIntersections(backup);
        setHeatingWireEditError("Impossible de tronquer le fil.");
        return false;
    }

    // 2) Premier pas forcé
    Intersection anchor = heatingWire.getListOfIntersections().get(heatingWire.getListOfIntersections().size() - 1);
    Intersection next = findNeighborIntersection(anchor, forcedDirection);

    if (next == null) {
        heatingWire.setIntersections(backup);
        setHeatingWireEditError("Impossible de tourner : pas d'intersection dans cette direction.");
        return false;
    }

    // Interdire demi-tour immédiat (optionnel mais recommandé)
    if (heatingWire.getListOfIntersections().size() >= 2) {
        Intersection prev = heatingWire.getListOfIntersections().get(heatingWire.getListOfIntersections().size() - 2);
        if (prev != null && next.getId() == prev.getId()) {
            heatingWire.setIntersections(backup);
            setHeatingWireEditError("Impossible de tourner : demi-tour interdit.");
            return false;
        }
    }

    if (!next.isValid()) {
        heatingWire.setIntersections(backup);
        setHeatingWireEditError("Impossible de tourner : zone interdite.");
        return false;
    }
    if (!isWirePointRespectingConstraints(heatingWire, next, false)) {
        heatingWire.setIntersections(backup);
        setHeatingWireEditError("Impossible de tourner : contraintes non respectées.");
        return false;
    }
    if (wouldExceedWireLength(heatingWire, next)) {
        heatingWire.setIntersections(backup);
        setHeatingWireEditError("Impossible de tourner : dépasse la longueur du fil.");
        return false;
    }

    heatingWire.addIntersection(next);

    // 3) Re-générer TOUTE LA FIN jusqu’à atteindre la longueur totale
    if (!continueAutoHeatingWireToFullLength()) {
        heatingWire.setIntersections(backup); // rollback
        if (getLastHeatingWireEditError() == null) {
            setHeatingWireEditError("Impossible de compléter le fil après la rotation.");
        }
        return false;
    }

    return true;
}
private boolean continueAutoHeatingWireToFullLength() {
    setHeatingWireEditError(null);

    if (membrane == null || membrane.getDimensions() == null || membrane.getDimensions().isEmpty()) {
        setHeatingWireEditError("Impossible : membrane absente.");
        return false;
    }
    if (heatingWire == null || heatingWire.getListOfIntersections() == null || heatingWire.getListOfIntersections().isEmpty()) {
        setHeatingWireEditError("Impossible : fil absent.");
        return false;
    }

    final float targetLen = heatingWire.getLength();
    final float spacing = membrane.getSpacing();
    final float EPS = 1e-3f;

    // Thermostat : on prend le premier (ou celui que tu utilises déjà)
    if (thermostats == null || thermostats.isEmpty() || thermostats.get(0) == null || thermostats.get(0).getPosition() == null) {
        setHeatingWireEditError("Impossible : thermostat absent.");
        return false;
    }
    final Position thermoPos = thermostats.get(0).getPosition();

    // Set used
    final Set<Intersection> used = new HashSet<>();
    for (Intersection it : heatingWire.getListOfIntersections()) {
        if (it != null) used.add(it);
    }

    // Calcul longueur actuelle
    float curLen = computeWirePathLength(heatingWire);

    // Boucle de complétion
    final int[][] DIRS4 = new int[][]{{+1,0},{-1,0},{0,+1},{0,-1}};
    final Map<String, Intersection> grid = buildGridLookup(); // même logique que ton append (row:col)
    if (grid == null) {
        setHeatingWireEditError("Impossible : grille membrane invalide.");
        return false;
    }

    while (curLen + EPS < targetLen) {
        final float remain = targetLen - curLen;

        Intersection last = heatingWire.getListOfIntersections().get(heatingWire.getListOfIntersections().size() - 1);

        int[] lastRC = toCell(last); // utilise la même origine/spacings que buildGridLookup
        int lr = lastRC[0], lc = lastRC[1];
        if (lr == Integer.MIN_VALUE) {
            setHeatingWireEditError("Point hors grille.");
            return false;
        }

        // candidats = voisins valides
        List<Intersection> cands = new ArrayList<>(4);
        List<int[]> candsDir = new ArrayList<>(4);

        for (int[] d : DIRS4) {
            Intersection n = grid.get((lr + d[0]) + ":" + (lc + d[1]));
            if (n == null || n.getPosition() == null) continue;
            if (!n.isValid()) continue;
            if (used.contains(n)) continue;
            if (!isWirePointRespectingConstraints(heatingWire, n, false)) continue;

            // si ce voisin dépasse, on le garde quand même (pour segment partiel)
            cands.add(n);
            candsDir.add(d);
        }

        if (cands.isEmpty()) {
            setHeatingWireEditError("Chemin invalide : fil coincé (impossible de compléter la longueur).");
            return false;
        }

        // IMPORTANT : choisir le candidat le plus proche du thermostat
        int bestIdx = -1;
        float bestD2 = Float.MAX_VALUE;

        for (int i = 0; i < cands.size(); i++) {
            Intersection n = cands.get(i);
            float dx = n.getPosition().getX() - thermoPos.getX();
            float dy = n.getPosition().getY() - thermoPos.getY();
            float d2 = dx * dx + dy * dy;
            if (d2 < bestD2) {
                bestD2 = d2;
                bestIdx = i;
            }
        }

        Intersection chosen = cands.get(bestIdx);

        // distance du pas (normalement spacing)
        float dx = chosen.getPosition().getX() - last.getPosition().getX();
        float dy = chosen.getPosition().getY() - last.getPosition().getY();
        float step = (float) Math.sqrt(dx * dx + dy * dy);

        // Si on peut ajouter le point entier
        if (curLen + step <= targetLen + EPS) {
            heatingWire.addIntersection(chosen);
            used.add(chosen);
            curLen += step;
            continue;
        }

        // Sinon : segment partiel pour finir EXACTEMENT
        float take = targetLen - curLen;
        if (take <= EPS) return true;

        float px, py;
        if (Math.abs(dx) >= Math.abs(dy)) {
            float sign = (dx > 0) ? 1f : -1f;
            px = last.getPosition().getX() + sign * take;
            py = last.getPosition().getY();
        } else {
            float sign = (dy > 0) ? 1f : -1f;
            px = last.getPosition().getX();
            py = last.getPosition().getY() + sign * take;
        }

        Intersection partial = new Intersection(new Position(px, py));
        if (!isWirePointRespectingConstraints(heatingWire, partial, false)) {
            setHeatingWireEditError("Chemin invalide : impossible de terminer (segment final).");
            return false;
        }

        heatingWire.addIntersection(partial);
        curLen += take;
        return true;
    }

    return true;
}
// à adapter si tu utilises membrane.getOrigin()
private Map<String, Intersection> buildGridLookup() {
    if (membrane == null || membrane.getDimensions() == null) return null;
    float spacing = membrane.getSpacing();
    if (spacing <= 0) return null;

    Position tmpOrigin = membrane.getOrigin();
    if (tmpOrigin == null) tmpOrigin = new Position(0, 0);
    final Position origin = tmpOrigin;

    Map<String, Intersection> grid = new HashMap<>();
    for (Intersection it : membrane.getDimensions()) {
        if (it == null || it.getPosition() == null) continue;
        int c = Math.round((it.getPosition().getX() - origin.getX()) / spacing);
        int r = Math.round((it.getPosition().getY() - origin.getY()) / spacing);
        grid.put(r + ":" + c, it);
    }
    return grid;
}

private int[] toCell(Intersection it) {
    if (it == null || it.getPosition() == null) return new int[]{Integer.MIN_VALUE, Integer.MIN_VALUE};
    float spacing = membrane.getSpacing();
    Position tmpOrigin = membrane.getOrigin();
    if (tmpOrigin == null) tmpOrigin = new Position(0, 0);
    final Position origin = tmpOrigin;

    int c = Math.round((it.getPosition().getX() - origin.getX()) / spacing);
    int r = Math.round((it.getPosition().getY() - origin.getY()) / spacing);
    return new int[]{r, c};
}
public boolean continueAutoHeatingWireFromLastWithRollback() {
    setHeatingWireEditError(null);

    if (heatingWire == null || heatingWire.getListOfIntersections() == null || heatingWire.getListOfIntersections().isEmpty()) {
        setHeatingWireEditError("Impossible : aucun fil existant.");
        return false;
    }

    List<Intersection> backup = new ArrayList<>(heatingWire.getListOfIntersections());

    Intersection last = heatingWire.getListOfIntersections().get(heatingWire.getListOfIntersections().size() - 1);

    boolean ok = continueAutoHeatingWireFrom(last);
    if (!ok) {
        heatingWire.setIntersections(backup); // (ou setListOfIntersections selon ton HeatingWire actuel)
        if (getLastHeatingWireEditError() == null) {
            setHeatingWireEditError("Impossible de compléter le fil depuis ce point.");
        }
        return false;
    }

    return true;
}

/**
 * Met à jour le chemin du fil chauffant à partir d'une intersection donnée (ancre)
 * en changeant la direction vers une intersection adjacente (cible).
 * Le fil est recalculé automatiquement à partir de ce point.
 * 
 * @param anchorIntersectionId ID de l'intersection sur le fil existant (point de départ)
 * @param targetIntersectionId ID de l'intersection adjacente (nouvelle direction)
 * @return true si le recalcul a réussi, false sinon
 */
public boolean updateHeatingWireFromPoint(int anchorIntersectionId, int targetIntersectionId) {
    System.out.println("[DEBUG Room] updateHeatingWireFromPoint appelé : anchor=" + anchorIntersectionId + ", target=" + targetIntersectionId);
    System.out.println("[DEBUG Room] HeatingWire object ID AU DÉBUT = " + (heatingWire != null ? System.identityHashCode(heatingWire) : "null"));
    if (heatingWire == null || membrane == null || membrane.getDimensions() == null) {
        System.out.println("[DEBUG Room] Échec : heatingWire=" + heatingWire + ", membrane=" + membrane);
        return false;
    }
    
    List<Intersection> wirePath = heatingWire.getListOfIntersections();
    System.out.println("[DEBUG Room] wirePath size = " + (wirePath != null ? wirePath.size() : "null"));
    if (wirePath == null || wirePath.isEmpty()) {
        System.out.println("[DEBUG Room] Échec : wirePath vide");
        return false;
    }
    
    // Trouver l'intersection ancre dans le fil existant
    int anchorIndex = -1;
    Intersection anchorIntersection = null;
    for (int i = 0; i < wirePath.size(); i++) {
        if (wirePath.get(i).getId() == anchorIntersectionId) {
            anchorIndex = i;
            anchorIntersection = wirePath.get(i);
            break;
        }
    }
    System.out.println("[DEBUG Room] Ancre trouvée : index=" + anchorIndex);
    
    if (anchorIndex == -1 || anchorIntersection == null) {
        System.out.println("[DEBUG Room] Échec : ancre non trouvée dans le fil");
        return false; // Ancre non trouvée dans le fil
    }
    
    // Trouver l'intersection cible dans la membrane
    Intersection targetIntersection = null;
    for (Intersection inter : membrane.getDimensions()) {
        if (inter.getId() == targetIntersectionId) {
            targetIntersection = inter;
            break;
        }
    }
    
    System.out.println("[DEBUG Room] Cible trouvée : " + (targetIntersection != null));
    if (targetIntersection == null) {
        System.out.println("[DEBUG Room] Échec : cible non trouvée dans la membrane");
        return false; // Cible non trouvée dans la membrane
    }
    
    // Vérifier que la cible est adjacente à l'ancre (grille orthogonale)
    boolean adjacent = areAdjacentOnGrid(anchorIntersection, targetIntersection);
    System.out.println("[DEBUG Room] areAdjacentOnGrid = " + adjacent);
    if (!adjacent) {
        System.out.println("[DEBUG Room] Échec : intersections non adjacentes");
        return false; // Pas adjacentes
    }
    
    // Conserver le chemin jusqu'à l'ancre (incluse)
    List<Intersection> newPath = new ArrayList<>();
    for (int i = 0; i <= anchorIndex; i++) {
        newPath.add(wirePath.get(i));
    }
    
    // Ajouter la cible comme prochain point
    newPath.add(targetIntersection);
    System.out.println("[DEBUG Room] Nouveau chemin créé, taille = " + newPath.size());
    
    // Remplacer le chemin du fil
    heatingWire.clearIntersections();
    for (Intersection inter : newPath) {
        heatingWire.addIntersection(inter);
    }
    System.out.println("[DEBUG Room] Chemin remplacé - MODE MANUEL");
    System.out.println("[DEBUG Room] APRÈS REMPLACEMENT : heatingWire.getListOfIntersections().size() = " + heatingWire.getListOfIntersections().size());
    System.out.println("[DEBUG Room] HeatingWire object ID = " + System.identityHashCode(heatingWire));
    
    // Compléter le reste du fil automatiquement depuis la nouvelle direction
    boolean continueSuccess = continueAutoHeatingWireFrom(targetIntersection);
    System.out.println("[DEBUG Room] Continuation automatique du fil : " + continueSuccess);
    
    return continueSuccess;
}

/**
 * Vérifie si deux intersections sont adjacentes sur la grille (horizontalement ou verticalement).
 * 
 * @param inter1 Première intersection
 * @param inter2 Deuxième intersection
 * @return true si les intersections sont adjacentes, false sinon
 */
private boolean areAdjacentOnGrid(Intersection inter1, Intersection inter2) {
    if (inter1 == null || inter2 == null || 
        inter1.getPosition() == null || inter2.getPosition() == null ||
        membrane == null) {
        return false;
    }
    
    float spacing = membrane.getSpacing();
    float dx = Math.abs(inter2.getPosition().getX() - inter1.getPosition().getX());
    float dy = Math.abs(inter2.getPosition().getY() - inter1.getPosition().getY());
    
    float tolerance = spacing * 0.1f; // 10% de tolérance
    
    // Adjacence horizontale (même Y, X différent d'un spacing)
    boolean horizontal = (dy < tolerance) && (Math.abs(dx - spacing) < tolerance);
    
    // Adjacence verticale (même X, Y différent d'un spacing)
    boolean vertical = (dx < tolerance) && (Math.abs(dy - spacing) < tolerance);
    
    return horizontal || vertical;
}


}
