package com.example.misalud

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Ejecutar sobre una instalación sin lecturas: verifica el flujo real con Hilt y Room. */
@RunWith(AndroidJUnit4::class)
class HealthAppFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun manualReadingsCanBeCreatedEditedAndDeletedAndOnboardingStaysCompleted() {
        rule.waitUntil(timeoutMillis = 15_000) { exists("Omitir") || exists("Inicio") }
        if (exists("Omitir")) rule.onNodeWithText("Omitir").performClick()
        waitForText("Inicio")

        rule.activityRule.scenario.recreate()
        waitForText("Inicio")
        rule.onNodeWithText("Omitir").assertDoesNotExist()
        scrollListTo("0 registros · 0 mediciones en total")

        addReading("120", "80", "100", "98", "Prueba automatizada A")
        addReading("140", "90", "120", "96", "Prueba automatizada B")
        scrollListTo("2 registros · 6 mediciones en total")
        scrollListTo("110.0")
        scrollListTo("130.0 / 85.0")
        scrollListTo("97.0")

        rule.onNodeWithText("Registros").performClick()
        waitForText("Mis registros")
        scrollListTo("Prueba automatizada B")
        rule.onNodeWithText("Prueba automatizada B").performClick()
        waitForText("Editar lectura")
        field("Glucosa en sangre").performScrollTo().performTextReplacement("130")
        rule.onNodeWithText("Guardar cambios").performScrollTo().performClick()
        waitForText("Mis registros")
        rule.onNodeWithText("Inicio").performClick()
        scrollListTo("115.0")

        // La recreación comprueba que Room conserva los registros y la bienvenida no reaparece.
        rule.activityRule.scenario.recreate()
        waitForText("Inicio")
        rule.onNodeWithText("Omitir").assertDoesNotExist()
        scrollListTo("115.0")

        rule.onNodeWithText("Registros").performClick()
        waitForText("Mis registros")
        requestDelete("Prueba automatizada B")
        rule.onNodeWithText("Cancelar").performClick()
        scrollListTo("2 registros guardados")
        scrollListTo("Prueba automatizada B")

        requestDelete("Prueba automatizada B")
        rule.onNodeWithText("Eliminar", substring = false).performClick()
        waitForText("Registro eliminado.")
        scrollListTo("1 registro guardado")
        rule.onNodeWithText("Inicio").performClick()
        scrollListTo("100.0")

        // Solo elimina las filas creadas por esta prueba; nunca borra la base de datos.
        rule.onNodeWithText("Registros").performClick()
        waitForText("Mis registros")
        requestDelete("Prueba automatizada A")
        rule.onNodeWithText("Eliminar", substring = false).performClick()
        waitForText("No hay registros")
    }

    private fun addReading(systolic: String, diastolic: String, glucose: String, oxygen: String, note: String) {
        rule.onNodeWithContentDescription("Agregar lectura").performClick()
        waitForText("Nueva lectura")
        field("Sistólica").performScrollTo().performTextReplacement(systolic)
        field("Diastólica").performScrollTo().performTextReplacement(diastolic)
        field("Glucosa en sangre").performScrollTo().performTextReplacement(glucose)
        field("Oxigenación (SpO₂)").performScrollTo().performTextReplacement(oxygen)
        field("Nota (opcional)").performScrollTo().performTextReplacement(note)
        rule.onNodeWithText("Guardar lectura").performScrollTo().performClick()
        waitForText("Inicio")
    }

    private fun requestDelete(note: String) {
        scrollListTo(note)
        rule.onNodeWithText(note).performTouchInput { swipeLeft() }
        waitForText("¿Eliminar este registro?")
    }

    private fun field(label: String) = rule.onNode(hasSetTextAction() and hasText(label))

    private fun scrollListTo(text: String) {
        rule.waitUntil(timeoutMillis = 15_000) {
            runCatching {
                rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
                rule.onAllNodesWithText(text, substring = false).onFirst().assertIsDisplayed()
            }.isSuccess
        }
    }

    private fun exists(text: String) = rule.onAllNodesWithText(text, substring = false).fetchSemanticsNodes().isNotEmpty()

    private fun waitForText(text: String) {
        rule.waitUntil(timeoutMillis = 15_000) { exists(text) }
        rule.waitForIdle()
    }
}
