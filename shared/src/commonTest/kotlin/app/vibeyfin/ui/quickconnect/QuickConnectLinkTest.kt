package app.vibeyfin.ui.quickconnect

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QuickConnectLinkTest {
    private val serverId: String = "8f1c2a9be4d34c7a9d0f6b5a1c2e3d4f"

    @Test
    fun aLinkNamesTheServerAndTheCode() {
        assertEquals("vibeyfin://quick-connect?server=$serverId&code=240772", QuickConnectLink(serverId, "240772").toUrl())
    }

    @Test
    fun aBuiltLinkIsReadBack() {
        val link = QuickConnectLink(serverId, "240772")

        assertEquals(link, QuickConnectLink.parse(link.toUrl()))
    }

    @Test
    fun extraParametersAreIgnored() {
        assertEquals(QuickConnectLink(serverId, "240772"), QuickConnectLink.parse("vibeyfin://quick-connect?utm=x&code=240772&server=$serverId"))
    }

    @Test
    fun aLinkForAnotherSchemeOrHostIsRefused() {
        assertNull(QuickConnectLink.parse("https://quick-connect?server=$serverId&code=240772"))
        assertNull(QuickConnectLink.parse("vibeyfin://item?server=$serverId&code=240772"))
    }

    @Test
    fun aCodeThatIsNotSixDigitsIsRefused() {
        assertNull(QuickConnectLink.parse("vibeyfin://quick-connect?server=$serverId&code=24077"))
        assertNull(QuickConnectLink.parse("vibeyfin://quick-connect?server=$serverId&code=2407721"))
        assertNull(QuickConnectLink.parse("vibeyfin://quick-connect?server=$serverId&code=24077a"))
    }

    @Test
    fun aLinkWithoutAServerOrACodeIsRefused() {
        assertNull(QuickConnectLink.parse("vibeyfin://quick-connect?code=240772"))
        assertNull(QuickConnectLink.parse("vibeyfin://quick-connect?server=&code=240772"))
        assertNull(QuickConnectLink.parse("vibeyfin://quick-connect?server=$serverId"))
        assertNull(QuickConnectLink.parse("not a link"))
    }
}
