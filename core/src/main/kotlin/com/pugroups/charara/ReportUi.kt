package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.pugroups.charara.logic.Level

/** A problem in a level, told to the maker of the game by mail. The game only prepares the letter; the player reads it and sends it. */
internal object Report {
    const val MAIL = "toufik.bid2@gmail.com"

    val REASONS = listOf(
        "المرحلة لا يمكن حلّها" to "puzzle",
        "خطأ في سؤال أو كلمة أو معلومة" to "book",
        "شيء لا يظهر جيدًا" to "search",
        "اللعبة تتوقف أو لا تستجيب" to "clock",
        "مشكلة أخرى" to "help"
    )

    fun subject(level: Level, reason: String) = "قصر شرارة: $reason [${level.id}]"

    /** `place` is where the level is ("المغرب · 12 من 83"), empty in the heart challenge. */
    fun body(app: CharaApp, level: Level, place: String, reason: String): String = listOf(
        "المشكلة: $reason", "", "اكتب التفاصيل هنا:", "", "", "",
        "--- معلومات تساعد على الإصلاح ---",
        "المرحلة: ${level.name}" + (if (place.isEmpty()) "" else " ($place)"),
        "النوع: ${app.typeLabel(level.type)}",
        "الرمز: ${level.id} / ${level.type.name} / ${level.ref}",
        "الإصدار: ${app.platform.about}",
        "الشاشة: ${Gdx.graphics.width}×${Gdx.graphics.height}"
    ).joinToString("\n")
}

/** Asks what is wrong with this level, then opens the mail app with the letter. */
class ReportModal(private val level: Level, private val place: String) : Modal() {
    override fun draw(app: CharaApp, ui: Ui, dt: Float) {
        val card = CardLayout(620f)
        card.title(ui, "الإبلاغ عن مشكلة", 42f)
        card.para(ui, level.name + (if (place.isEmpty()) "" else " · $place"), 24f, Pal.GOLD)
        card.para(ui, "اختر المشكلة، فتُفتح رسالة بريد جاهزة فيها رقم المرحلة ونوع هاتفك. أضف ما تريد ثم أرسلها.", 24f, Pal.MUTED)
        for ((reason, icon) in Report.REASONS) card.button(reason, icon = icon) {
            app.closeModal()
            val body = Report.body(app, level, place, reason)
            if (!app.platform.writeMail(Report.MAIL, Report.subject(level, reason), body)) {
                Gdx.app.clipboard.contents = Report.MAIL + "\n" + Report.subject(level, reason) + "\n\n" + body
                app.toast("لا يوجد تطبيق بريد. نُسخ البلاغ، فأرسله إلى " + Report.MAIL, 6f)
            }
        }
        card.button("إلغاء", icon = "close") { app.closeModal() }
        card.draw(ui)
    }
}
