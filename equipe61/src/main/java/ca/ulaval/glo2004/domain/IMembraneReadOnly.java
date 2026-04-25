package ca.ulaval.glo2004.domain;

import ca.ulaval.glo2004.utils.Position;

import java.util.List;

public interface IMembraneReadOnly {
    Position getOrigin();
    List<Intersection> getDimensions();
}
