package ca.ulaval.glo2004.domain;

import java.util.List;

public interface IHeatingWireReadOnly {
    float getLength();
    List<Intersection> getListOfIntersections();
}
