package com.badgerific.jarvisainext.commands

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfflineCommandRouterTest {
    private val router = OfflineCommandRouter()

    @Test fun homeAliasesAreTrusted() {
        assertEquals(ActionRisk.TRUSTED, router.parse("home")?.risk)
        assertEquals("navigation.home", router.parse("go home")?.id)
    }

    @Test fun backAliasesAreTrusted() {
        assertEquals("navigation.back", router.parse("back")?.id)
        assertEquals(ActionRisk.TRUSTED, router.parse("go back")?.risk)
    }

    @Test fun openingSettingsIsRecognized() {
        assertEquals("settings.open", router.parse(" Open Settings ")?.id)
    }

    @Test fun deletionIsAlwaysCritical() {
        assertEquals(ActionRisk.CRITICAL, router.parse("delete files")?.risk)
    }

    @Test fun unknownCommandsAreNotGuessed() {
        assertNull(router.parse("send a message to Alex"))
    }
}
