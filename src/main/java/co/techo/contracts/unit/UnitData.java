package co.techo.contracts.unit;

import java.math.BigDecimal;

public record UnitData(String code, UnitType type, BigDecimal areaM2, int bedrooms, long baseRent) {
}
