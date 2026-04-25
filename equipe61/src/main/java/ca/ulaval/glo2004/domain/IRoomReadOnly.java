package ca.ulaval.glo2004.domain;

import java.util.List;
import ca.ulaval.glo2004.utils.Position;

public interface IRoomReadOnly {
    int getId();
    List<Position> getDimension();
    List<IFurnitureReadOnly> getFurnitureList();
    List<IDiversElementReadOnly> getListDiversElements();
    IHeatingWireReadOnly getHeatingWire();
    IMembraneReadOnly getMembrane();
}
