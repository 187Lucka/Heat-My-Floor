package ca.ulaval.glo2004.domain;

import ca.ulaval.glo2004.utils.Dimension;
import ca.ulaval.glo2004.utils.Position;

public interface IHeatingElementReadOnly {
    int getId();
    Dimension getDimension();
    Position getPosition();
    float getRotation();
    boolean isAnchoredLeft();
    boolean isAnchoredRight();
    boolean isAnchoredTop();
    boolean isAnchoredBottom();
    int getWallId();
    float getDistanceOnWall();
}