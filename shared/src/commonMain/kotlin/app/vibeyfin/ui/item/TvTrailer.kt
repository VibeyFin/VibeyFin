package app.vibeyfin.ui.item

/** A TV page plays only what the server holds; a page on the web is dropped, and with none left the page has no Trailer button. */
fun Trailer?.serverHostedOrNull(): Trailer.Local? = this as? Trailer.Local
