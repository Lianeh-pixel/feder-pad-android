package io.github.lianehpixel.federpad.daten

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile

/**
 * Liest und schreibt die Listen im Ordner, den Lia einmal auswählt:
 * Handy › HiDrive › System › Feder Notes. Den Ordner „System“ gleicht die App „Files“ mit HiDrive ab.
 * Wählt Lia „HiDrive“ oder „System“, legt Notes die fehlenden Unterordner selbst an.
 */
class Ablage(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("feder-pad", Context.MODE_PRIVATE)

    var ordnerUri: Uri?
        get() = prefs.getString("ordner", null)?.let(Uri::parse)
        set(v) { prefs.edit().putString("ordner", v?.toString()).apply() }

    /**
     * Gewählten Ordner merken. Bei „HiDrive“ bzw. „System“ werden „System“ und „Feder Notes“
     * angelegt, falls sie fehlen. Listen aus dem bisherigen Ordner werden hineinKOPIERT:
     * nichts gelöscht, nichts überschrieben, der alte Ordner bleibt stehen.
     */
    fun ordnerMerken(uri: Uri) {
        ctx.contentResolver.takePersistableUriPermission(uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        val alt = ordner()
        var ziel = DocumentFile.fromTreeUri(ctx, uri)
        if (ziel != null && ziel.canWrite()) {
            fun unter(d: DocumentFile, name: String): DocumentFile? =
                d.findFile(name)?.takeIf { it.isDirectory } ?: d.createDirectory(name)
            if (ziel.name == "HiDrive") ziel = unter(ziel, "System")
            if (ziel != null && ziel.name == "System") ziel = unter(ziel, ZIEL_NAME)
        }
        val neu = ziel ?: DocumentFile.fromTreeUri(ctx, uri)
        ordnerUri = neu?.uri ?: uri
        val n = ordner()
        if (alt != null && n != null && alt.uri != n.uri) kopieren(alt, n)
    }

    private fun kopieren(von: DocumentFile, nach: DocumentFile) {
        val da = nach.listFiles().mapNotNull { it.name }.toSet()
        for (f in von.listFiles()) {
            val name = f.name ?: continue
            if (!f.isFile || !name.endsWith(".md") || name.startsWith(".") || name in da) continue
            runCatching {
                val bytes = ctx.contentResolver.openInputStream(f.uri)!!.use { it.readBytes() }
                val z = nach.createFile("application/octet-stream", name) ?: return@runCatching
                ctx.contentResolver.openOutputStream(z.uri, "wt")!!.use { it.write(bytes) }
            }
        }
    }

    /** Lesbarer Name des gewählten Ordners, z. B. „HiDrive/System/Feder Notes“. */
    fun ordnerName(): String {
        val u = ordnerUri ?: return ""
        val id = runCatching {
            if (DocumentsContract.isDocumentUri(ctx, u)) DocumentsContract.getDocumentId(u) else DocumentsContract.getTreeDocumentId(u)
        }.getOrNull() ?: return ""
        return id.substringAfter(':').ifEmpty { id }
    }

    /** Noch der alte Speicherort (bis Dezember 2026): Notes fragt einmal nach dem neuen. */
    val veraltet: Boolean get() = ordnerName().trimEnd('/').let { it == "HiDrive/Dokumente/Notes" || it == "HiDrive/Notizen" }

    companion object { const val ZIEL_NAME = "Feder Notes" }

    private fun ordner(): DocumentFile? {
        val u = ordnerUri ?: return null
        val d = DocumentFile.fromTreeUri(ctx, u) ?: return null
        return if (d.exists() && d.canWrite()) d else null
    }

    val bereit: Boolean get() = ordner() != null

    fun alleListen(): List<Liste> {
        val o = ordner() ?: return emptyList()
        val listen = o.listFiles()
            .filter { it.isFile && (it.name ?: "").endsWith(".md") && !(it.name ?: "").startsWith(".") }
            .mapNotNull { f ->
                runCatching {
                    val text = ctx.contentResolver.openInputStream(f.uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
                    var l = Format.lesen(f.name!!, text, f.lastModified())
                    if (l.ohneId) {
                        // Von Hand geschriebene Zeilen bekommen einmalig eine feste ID.
                        l = l.copy(ohneId = false)
                        schreibenIn(o, l)
                    }
                    l
                }.getOrNull()
            }
        return listen.sortedWith(compareBy<Liste>({ it.pos }, { it.name.lowercase() }))
    }

    private fun schreibenIn(o: DocumentFile, l: Liste): String {
        val name = dateiname(l.name)
        val f = o.findFile(name) ?: o.createFile("application/octet-stream", name)
            ?: throw IllegalStateException("Datei $name konnte nicht angelegt werden.")
        ctx.contentResolver.openOutputStream(f.uri, "wt")!!.use { it.write(Format.schreiben(l).toByteArray(Charsets.UTF_8)) }
        return f.name ?: name
    }

    fun schreiben(l: Liste): String {
        val o = ordner() ?: throw IllegalStateException("Kein Ordner gewählt.")
        return schreibenIn(o, l)
    }

    fun loeschen(datei: String) {
        ordner()?.findFile(datei)?.delete()
    }
}
