package ca.ulaval.glo2004.domain;

import ca.ulaval.glo2004.utils.Position;

import java.util.ArrayList;
import java.util.List;

/**
 * Représente la membrane posée sur la pièce.
 * - origin : point (0,0) de la grille dans le repère de la pièce
 * - spacing : distance entre deux intersections (en pouces)
 * - dimensions : liste de toutes les intersections de la membrane
 */
public class Membrane /* implements IMembraneReadOnly si tu as déjà l'interface */ {

    private Position origin;
    private float spacing;                     // distance entre les intersections
    private List<Intersection> dimensions;     // intersections de la membrane

    // --- CONSTRUCTEURS ------------------------------------------------------

    public Membrane(Position origin, float spacing) {
        this.origin = origin;
        this.spacing = spacing;
        this.dimensions = new ArrayList<>();
    }

    public Membrane() {
        // constructeur vide si besoin par le reste du code
        this.origin = new Position(0, 0);
        this.spacing = 4f; // valeur par défaut (ex : 4 pouces)
        this.dimensions = new ArrayList<>();
    }

    // --- GETTERS ------------------------------------------------------------

    public Position getOrigin() {
        return origin;
    }

    public float getSpacing() {
        return spacing;
    }

    /**
     * Liste complète des intersections de la membrane.
     */
    public List<Intersection> getDimensions() {
        return dimensions;
    }

    // --- SETTERS ------------------------------------------------------------

    public void setOrigin(Position origin) {
        this.origin = origin;
    }

    public void setSpacing(float spacing) {
        this.spacing = spacing;
    }

    public void setDimensions(List<Intersection> dimensions) {
        this.dimensions = dimensions;
    }

    // --- MÉTHODES UTILITAIRES ----------------------------------------------

    /**
     * Ajoute une intersection à la membrane.
     */
    public void addIntersection(Intersection intersection) {
        this.dimensions.add(intersection);
    }

    /**
     * Supprime toutes les intersections (utile si on régénère la membrane).
     */
    public void clearIntersections() {
        this.dimensions.clear();
    }
}
