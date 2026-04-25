package ca.ulaval.glo2004.domain;

import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.FurnitureType;
import ca.ulaval.glo2004.utils.Position;

public class Furniture implements IFurnitureReadOnly {
    private int id;
    private boolean isDrain;
    private FurnitureType type;
    private Dimension dimension;
    private Position position;

    private Float drainLocalX;
    private Float drainLocalY;
    private Float drainDiameter; // Diamètre du drain en pouces

    public int getId() { return id; }
    public boolean getIsDrain() { return isDrain; }
    public FurnitureType getType() { return type; }
    public Dimension getDimension() { return dimension; }
    public Position getPosition() { return position; }

    public void setId(int id) { this.id = id; }
    public void setType(FurnitureType type) { this.type = type; }
    public void setDimension(Dimension dimension) { this.dimension = dimension; }
    public void setPosition(Position position) { this.position = position; }

    public void setIsDrain(boolean drain) { this.isDrain = drain; }
    public Float getDrainLocalX() { return drainLocalX; }
    public Float getDrainLocalY() { return drainLocalY; }
    public Float getDrainDiameter() { return drainDiameter; }
    public void setDrainDiameter(Float diameter) { this.drainDiameter = diameter; }

    public void setDrainLocalPosition(Float xLocal, Float yLocal) {
        this.drainLocalX = xLocal;
        this.drainLocalY = yLocal;
        this.isDrain = (xLocal != null && yLocal != null);
    }

    public void clearDrain() {
        this.isDrain = false;
        this.drainLocalX = null;
        this.drainLocalY = null;
        this.drainDiameter = null;
    }

    public boolean hasDrain() {
        return getIsDrain()
                && getDrainLocalX() != null
                && getDrainLocalY() != null;
    }

    public Position getDrainWorldPosition() {
        if (!hasDrain() || getPosition() == null) {
            return null;
        }
        float worldX = getPosition().getX() + getDrainLocalX();
        float worldY = getPosition().getY() + getDrainLocalY();
        return new Position(worldX, worldY);
    }
}
