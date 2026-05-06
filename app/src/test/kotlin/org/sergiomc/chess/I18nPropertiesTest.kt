package org.sergiomc.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.Properties

class I18nPropertiesTest {
    private val basePath = "C:/workspaces/projects/VoteChess/app/src/main/assets/i18n/"

    @Test
    fun `test spanish properties encoding and content`() {
        val props = Properties()
        val file = File(basePath + "messages_es.properties")
        InputStreamReader(file.inputStream(), StandardCharsets.UTF_8).use { reader ->
            props.load(reader)
        }
        // Imprime el valor leído para depuración
        println("password property: ${props.getProperty("password")}")
        println("recover_password_title: ${props.getProperty("recover_password_title")}")
        println("elo_group_name_label: ${props.getProperty("elo_group_name_label")}")
        println("bot_member: ${props.getProperty("bot_member")}")
        println("piece_pawn: ${props.getProperty("piece_pawn")}")
        // Verifica que la ñ y acentos se leen correctamente
        assertEquals("Contraseña", props.getProperty("password"))
        assertTrue(props.getProperty("recover_password_title")!!.contains("ñ"))
        assertTrue(props.getProperty("bot_level_1")!!.contains("á"))
        assertTrue(props.getProperty("language_name.en")!!.contains("é"))
        assertTrue(props.getProperty("bot_level_4")!!.contains("í"))
        assertTrue(props.getProperty("my_games_col_code")!!.contains("ó"))
    }

    @Test
    fun `test english properties encoding and content`() {
        val props = Properties()
        val file = File(basePath + "messages_en.properties")
        InputStreamReader(file.inputStream(), StandardCharsets.UTF_8).use { reader ->
            props.load(reader)
        }
        // Verifica que no hay caracteres extraños en inglés
        assertEquals("Password", props.getProperty("password"))
        assertEquals("Change password", props.getProperty("change_password"))
        assertEquals("Pawn", props.getProperty("piece_pawn"))
    }
}
