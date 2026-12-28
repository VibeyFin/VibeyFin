package app.vibeyfin.ui.quickconnect

private const val LINK_SCHEME: String = "vibeyfin"
private const val LINK_HOST: String = "quick-connect"
private const val SERVER_KEY: String = "server"
private const val CODE_KEY: String = "code"
private const val MAX_SERVER_ID_LENGTH: Int = 64

/** What the TV's QR code holds: the server and the code, never a token. */
data class QuickConnectLink(val serverId: String, val code: String) {
    fun toUrl(): String = "$LINK_SCHEME://$LINK_HOST?$SERVER_KEY=$serverId&$CODE_KEY=$code"

    companion object {
        fun parse(url: String): QuickConnectLink? {
            val prefix: String = "$LINK_SCHEME://$LINK_HOST?"
            if (!url.startsWith(prefix)) return null

            val parameters: Map<String, String> = url.removePrefix(prefix).split("&")
                .mapNotNull { pair -> pair.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }
                .toMap()
            val serverId: String = parameters[SERVER_KEY].orEmpty()
            val code: String = parameters[CODE_KEY].orEmpty()
            val validServer: Boolean = serverId.isNotBlank() && serverId.length <= MAX_SERVER_ID_LENGTH
            val validCode: Boolean = code.length == QUICK_CONNECT_CODE_LENGTH && code.all { it.isDigit() }

            return if (validServer && validCode) QuickConnectLink(serverId, code) else null
        }
    }
}
