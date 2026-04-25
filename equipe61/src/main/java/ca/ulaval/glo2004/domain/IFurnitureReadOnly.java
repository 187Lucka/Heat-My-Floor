package ca.ulaval.glo2004.domain;

import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.FurnitureType;
import ca.ulaval.glo2004.utils.Position;

public interface IFurnitureReadOnly {
    int getId();
    FurnitureType getType();
    Dimension getDimension();
    Position getPosition();

    boolean getIsDrain();
    Float getDrainLocalX();
    Float getDrainLocalY();
    Float getDrainDiameter();
    Position getDrainWorldPosition();
    boolean hasDrain();
}
