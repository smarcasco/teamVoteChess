package org.sergiomc.chess.domain.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionCheckServiceTest {

    @Test
    fun `marks update required when current version is lower`() {
        assertTrue(isAppVersionOutdated(currentVersion = "0.1.5", minimumVersion = "0.1.6"))
    }

    @Test
    fun `does not require update when versions are equal`() {
        assertFalse(isAppVersionOutdated(currentVersion = "0.1.6", minimumVersion = "0.1.6"))
    }

    @Test
    fun `does not require update when current version is higher`() {
        assertFalse(isAppVersionOutdated(currentVersion = "0.1.7", minimumVersion = "0.1.6"))
    }

    @Test
    fun `supports prefixed and suffixed semantic versions`() {
        assertTrue(isAppVersionOutdated(currentVersion = "v0.1.5-beta1", minimumVersion = "0.1.6"))
    }

    @Test
    fun `major version wins over minor and patch`() {
        assertFalse(isAppVersionOutdated(currentVersion = "1.0.0", minimumVersion = "0.99.99"))
    }

    @Test
    fun `marks update required when major version is lower`() {
        assertTrue(isAppVersionOutdated(currentVersion = "0.99.99", minimumVersion = "1.0.0"))
    }

    @Test
    fun `minor double-digit is compared numerically not lexicographically`() {
        // "1.9.0" < "1.10.0" numerically → update required
        assertTrue(isAppVersionOutdated(currentVersion = "1.9.0", minimumVersion = "1.10.0"))
    }

    @Test
    fun `higher minor version is not outdated`() {
        assertFalse(isAppVersionOutdated(currentVersion = "1.10.0", minimumVersion = "1.9.9"))
    }

    @Test
    fun `patch double-digit is compared numerically`() {
        assertTrue(isAppVersionOutdated(currentVersion = "0.1.9", minimumVersion = "0.1.10"))
    }

    @Test
    fun `empty version strings do not crash and default to zero`() {
        // Both parse to 0.0.0 → not outdated
        assertFalse(isAppVersionOutdated(currentVersion = "", minimumVersion = ""))
    }

    @Test
    fun `missing patch segment defaults to zero`() {
        // "0.1" == "0.1.0" → not outdated
        assertFalse(isAppVersionOutdated(currentVersion = "0.1", minimumVersion = "0.1.0"))
    }
}

