package com.pugroups.charara

/** The palace (3D room, tabs for the rooms, shop panel). */
class HubScreen(private val app: CharaApp, private val bump: Boolean) : Screen {
    override fun draw(ui: Ui, dt: Float) {
        ui.text("قصر شرارة", Ui.DW / 2f, 300f, 60f, Pal.GOLD, Al.C)
        if (ui.button(110f, 500f, 500f, 90f, "العب", true)) app.playCurrent()
        if (ui.button(110f, 620f, 500f, 90f, "المراحل")) app.goMap()
    }
}
