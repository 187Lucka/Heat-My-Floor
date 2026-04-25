package ca.ulaval.glo2004.domain;

import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.Position;
import ca.ulaval.glo2004.utils.ElementType;

public class DiversElement {
    private int id;
    private Dimension dimension;
    private Position position;
    private ElementType type;

    public int getId() { return id; }
    public Dimension getDimension() { return dimension; }
    public Position getPosition() { return position; }
    public ElementType getType() { return type; }
}
