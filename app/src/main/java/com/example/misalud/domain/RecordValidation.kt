package com.example.misalud.domain

/** Límites de captura para detectar errores de escritura; no clasifican el estado de salud. */
object RecordValidation {
    fun validate(
        systolic: String,
        diastolic: String,
        glucose: String,
        oxygen: String,
        notes: String = ""
    ): Map<String, String> = buildMap {
        val systolicValue = systolic.trim().toIntOrNull()
        val diastolicValue = diastolic.trim().toIntOrNull()
        val glucoseValue = parseGlucose(glucose)
        val oxygenValue = oxygen.trim().toIntOrNull()
        if (systolicValue == null || systolicValue !in 1..400) {
            put("systolic", "Escribe un número entero entre 1 y 400.")
        }
        if (diastolicValue == null || diastolicValue !in 1..400) {
            put("diastolic", "Escribe un número entero entre 1 y 400.")
        }
        if (systolicValue != null && diastolicValue != null && systolicValue <= diastolicValue) {
            put("systolic", "La sistólica debe ser mayor que la diastólica.")
        }
        if (glucoseValue == null || !glucoseValue.isFinite() || glucoseValue <= 0 || glucoseValue > 2000) {
            put("glucose", "Escribe un valor mayor que 0 y hasta 2000.")
        }
        if (oxygenValue == null || oxygenValue !in 1..100) {
            put("oxygen", "Escribe un porcentaje entero entre 1 y 100.")
        }
        if (notes.length > 500) put("notes", "Las notas admiten hasta 500 caracteres.")
    }

    fun parseGlucose(value: String): Double? = value.trim().replace(',', '.').toDoubleOrNull()
}
