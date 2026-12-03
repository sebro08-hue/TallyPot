package com.tallypot.app.domain.model

/** Tipo de magnitud: solo se pueden convertir unidades del mismo tipo. */
enum class Dimension { MASS, VOLUME, COUNT }

/**
 * Unidades de medida soportadas.
 *
 * [toBase] convierte a la unidad base de su dimensión:
 * gramos (masa), mililitros (volumen) o unidades (conteo).
 */
enum class MeasureUnit(val label: String, val dimension: Dimension, val toBase: Double) {
    GRAM("g", Dimension.MASS, 1.0),
    KILOGRAM("kg", Dimension.MASS, 1000.0),
    POUND("lb", Dimension.MASS, 453.592),
    MILLILITER("ml", Dimension.VOLUME, 1.0),
    LITER("L", Dimension.VOLUME, 1000.0),
    TEASPOON("cdta", Dimension.VOLUME, 5.0),
    TABLESPOON("cda", Dimension.VOLUME, 15.0),
    CUP("taza", Dimension.VOLUME, 240.0),
    UNIT("unidad", Dimension.COUNT, 1.0);

    /** Unidades a las que se puede convertir esta (incluida ella misma). */
    fun compatibleUnits(): List<MeasureUnit> = entries.filter { it.dimension == dimension }

    /** Convierte [amount] expresado en esta unidad a [target]. */
    fun convert(amount: Double, target: MeasureUnit): Double {
        require(dimension == target.dimension) {
            "No se puede convertir $label a ${target.label}"
        }
        return amount * toBase / target.toBase
    }
}
