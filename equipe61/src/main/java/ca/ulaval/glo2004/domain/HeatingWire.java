package ca.ulaval.glo2004.domain;

import java.util.ArrayList;
import java.util.List;

public class HeatingWire implements IHeatingWireReadOnly {

    // Longueur cible du fil en pouces
    private float length;

    // Chemin du fil : liste d'intersections de la membrane
    private List<Intersection> intersections = new ArrayList<>();

    public HeatingWire(float length) {
        this.length = length;
    }

    // ================= IHeatingWireReadOnly =================

    @Override
    public float getLength() {
        return length;
    }

    @Override
    public List<Intersection> getListOfIntersections() {
        return intersections;
    }

    // ================= Getters / setters en écriture interne =================

    public void setLength(float length) {
        this.length = length;
    }

    public void setIntersections(List<Intersection> intersections) {
        this.intersections = intersections;
    }

    public void clearIntersections() {
        intersections.clear();
    }

    public void addIntersection(Intersection intersection) {
        intersections.add(intersection);
    }
}
