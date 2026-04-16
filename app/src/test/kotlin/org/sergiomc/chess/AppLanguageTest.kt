package org.sergiomc.chess

import android.content.Context
import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations

class AppLanguageTest {

    @Mock
    private lateinit var mockContext: Context

    @Mock
    private lateinit var mockPrefs: SharedPreferences

    @Mock
    private lateinit var mockEditor: SharedPreferences.Editor

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        `when`(mockContext.getSharedPreferences(anyString(), anyInt())).thenReturn(mockPrefs)
        `when`(mockPrefs.edit()).thenReturn(mockEditor)
        `when`(mockEditor.putString(anyString(), anyString())).thenReturn(mockEditor)
    }

    @Test
    fun testFromCode() {
        assertEquals(AppLanguage.English, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.Spanish, AppLanguage.fromCode("es"))
        assertEquals(AppLanguage.Spanish, AppLanguage.fromCode("invalid"))
        assertEquals(AppLanguage.Spanish, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.English, AppLanguage.fromCode("EN"))
    }

    @Test
    fun testSaveLastLanguage() {
        AppLanguage.saveLastLanguage(mockContext, AppLanguage.English)
        verify(mockEditor).putString("last_language_code", "en")
        verify(mockEditor).apply()
    }

    @Test
    fun testGetLastLanguage_Default() {
        `when`(mockPrefs.getString("last_language_code", null)).thenReturn(null)
        assertEquals(AppLanguage.English, AppLanguage.getLastLanguage(mockContext))
    }

    @Test
    fun testGetLastLanguage_Stored() {
        `when`(mockPrefs.getString("last_language_code", null)).thenReturn("es")
        assertEquals(AppLanguage.Spanish, AppLanguage.getLastLanguage(mockContext))
    }

    @Test
    fun testSaveLanguageForUser() {
        val email = "test@example.com"
        AppLanguage.saveLanguageForUser(mockContext, email, AppLanguage.Spanish)
        verify(mockEditor).putString("user_language_$email", "es")
        verify(mockEditor).apply()
    }

    @Test
    fun testGetLanguageForUser_NotFound() {
        `when`(mockPrefs.getString(anyString(), anyString())).thenReturn(null)
        assertNull(AppLanguage.getLanguageForUser(mockContext, "test@example.com"))
    }

    @Test
    fun testGetLanguageForUser_Found() {
        val email = "test@example.com"
        `when`(mockPrefs.getString("user_language_$email", null)).thenReturn("en")
        assertEquals(AppLanguage.English, AppLanguage.getLanguageForUser(mockContext, email))
    }
}
