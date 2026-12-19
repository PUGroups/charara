package com.pugroups.charara

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter
import com.pugroups.charara.logic.GameData

class CharaApp : ApplicationAdapter() {
    private lateinit var batch: SpriteBatch
    private lateinit var font: BitmapFont
    private lateinit var data: GameData

    override fun create() {
        batch = SpriteBatch()
        data = GameData.load { Gdx.files.internal("data/$it.json").readString("UTF-8") }
        val generator = FreeTypeFontGenerator(Gdx.files.internal("fonts/Tajawal-Bold.ttf"))
        val parameter = FreeTypeFontParameter()
        parameter.size = 64
        parameter.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "\u0629\u0631\u0627\uFEAE\uFEB7"
        font = generator.generateFont(parameter)
        generator.dispose()
    }

    override fun render() {
        Gdx.gl.glClearColor(0.10f, 0.06f, 0.03f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        batch.begin()
        font.draw(batch, "\u0629\u0631\u0627\uFEAE\uFEB7", 40f, 400f)
        font.draw(batch, "levels " + data.levels.size, 40f, 300f)
        batch.end()
    }

    override fun dispose() {
        batch.dispose()
        font.dispose()
    }
}
