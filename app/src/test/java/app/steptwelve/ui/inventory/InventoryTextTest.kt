package app.steptwelve.ui.inventory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class InventoryTextTest {
    @Test fun `lists every prompt with trimmed answers and leaves blanks empty`() {
        val default = Locale.getDefault()
        Locale.setDefault(Locale.US)
        try {
            val answers = List(INVENTORY_PROMPTS.size) { "" }.toMutableList().apply {
                this[0] = "  At my boss for the meeting.  "
                this[4] = "Yes, to Sam."
            }
            val text = inventoryText(LocalDate.of(2026, 12, 25), answers)
            assertTrue(text.startsWith("Nightly inventory, December 25, 2026\n\nResentful?\nAt my boss for the meeting.\n\nSelfish in action?\n\nDishonest?"))
            assertTrue("Owe an apology?\nYes, to Sam.\n\n" in text)
            assertTrue(text.endsWith("Thinking of myself most of the time?\n"))
            assertEquals(INVENTORY_PROMPTS.size, INVENTORY_PROMPTS.count { it in text })
        } finally {
            Locale.setDefault(default)
        }
    }
}
