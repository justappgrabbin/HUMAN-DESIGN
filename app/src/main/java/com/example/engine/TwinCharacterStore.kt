package com.example.engine

import android.content.Context
import android.util.Base64
import java.io.File

/** How the twin looks: the character made for it, and a picture of it. It has no effect on its traits. */
data class TwinCharacter(val name: String, val lookJson: String, val pictureFile: File, val savedAtMs: Long)

/** Keeps the twin's character on this phone, and the one before it, so a change can always be taken back. */
class TwinCharacterStore(context: Context, ownerUid: String) {
    private val dir = File(context.filesDir, "twin_character/${ownerUid.ifBlank { "local" }.hashCode()}")
    private val look = File(dir, "look.json")
    private val picture = File(dir, "picture.jpg")
    private val lookBefore = File(dir, "look.before.json")
    private val pictureBefore = File(dir, "picture.before.jpg")

    val canGoBack: Boolean get() = lookBefore.exists() && pictureBefore.exists()

    fun read(): TwinCharacter? {
        if (!look.exists() || !picture.exists()) return null
        val json = look.readText()
        val name = runCatching { org.json.JSONObject(json).optString("name") }.getOrDefault("")
        return TwinCharacter(name.ifBlank { "Character" }, json, picture, look.lastModified())
    }

    fun wear(lookJson: String, pictureBase64: String): TwinCharacter? {
        org.json.JSONObject(lookJson).getJSONObject("look") // refuse anything that is not a character
        val bytes = Base64.decode(pictureBase64, Base64.DEFAULT)
        dir.mkdirs()
        if (look.exists() && picture.exists()) {
            look.copyTo(lookBefore, overwrite = true)
            picture.copyTo(pictureBefore, overwrite = true)
        }
        look.writeText(lookJson)
        picture.writeBytes(bytes)
        return read()
    }

    /** Put the one before back on. The current one becomes the one before, so this can be undone too. */
    fun goBack(): TwinCharacter? {
        if (!canGoBack) return read()
        val json = look.readText()
        val bytes = picture.readBytes()
        lookBefore.copyTo(look, overwrite = true)
        pictureBefore.copyTo(picture, overwrite = true)
        lookBefore.writeText(json)
        pictureBefore.writeBytes(bytes)
        return read()
    }
}
