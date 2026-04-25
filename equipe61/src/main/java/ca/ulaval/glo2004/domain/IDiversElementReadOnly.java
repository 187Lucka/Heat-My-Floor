package ca.ulaval.glo2004.domain;

import ca.ulaval.glo2004.utils.ElementType;
import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.Position;

public interface IDiversElementReadOnly {
    int getId();
    ElementType getType();
    Dimension getDimension();
    Position getPosition();
}
