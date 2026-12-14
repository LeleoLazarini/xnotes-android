package com.xnotes.settings

/** How the editor toolbar is drawn; one setting for both the paged and the canvas bar. */
data class ToolbarLook(
    val position: ToolbarPosition = ToolbarPosition.TOP,
    val size: ToolbarSize = ToolbarSize.REGULAR,
    /** A rounded pill over the canvas instead of a strip along the pane's edge. */
    val floating: Boolean = true,
    /** The paged bar folds related tools into a few group buttons instead of one button each. */
    val grouped: Boolean = true,
    /** What the pencil case (the bar) is made of. */
    val case: ToolbarCase = ToolbarCase.LEATHER,
)

/** Which edge of its pane the toolbar runs along. */
enum class ToolbarPosition(val id: String) {
    TOP("top"),
    BOTTOM("bottom"),
    LEFT("left"),
    RIGHT("right");

    val vertical: Boolean get() = this == LEFT || this == RIGHT

    companion object {
        fun fromId(id: String): ToolbarPosition = entries.find { it.id == id } ?: TOP
    }
}

/** How big the toolbar's buttons are. */
enum class ToolbarSize(val id: String) {
    COMPACT("compact"),
    REGULAR("regular"),
    COMFORTABLE("comfortable");

    companion object {
        fun fromId(id: String): ToolbarSize = entries.find { it.id == id } ?: REGULAR
    }
}

/** The material the toolbar (his "estojo") is drawn in. */
enum class ToolbarCase(val id: String) {
    CLASSIC("classic"),
    GLASS("glass"),
    LEATHER("leather"),
    WOOD("wood"),
    DENIM("denim"),
    METAL("metal"),
    CANDY("candy"),
    MIDNIGHT("midnight");

    companion object {
        fun fromId(id: String): ToolbarCase = entries.find { it.id == id } ?: LEATHER
    }
}
