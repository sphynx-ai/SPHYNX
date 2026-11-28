package com.sphynx.ai

import android.content.Context
import com.sphynx.core.Diag
import com.sphynx.universal.perception.PerceptionMetrics
import java.io.File

// THE PERCEPTION CHECK (Phase 15, step V2; WP-01). Measures the minimap detector against a REVIEWED labelled set the owner
// puts in Sphynx-Storage/Input/perception_eval/ (images/*.png|jpg, labels/*.txt in YOLO form, classes.txt), for example
// a Roboflow export after checking the boxes. The automatic labels the app draws are not ground truth (they come partly
// from the detector itself), so without a reviewed set the check says so instead of measuring. It reports precision,
// recall and F1 per class, the calibration error and the time per picture, and exports the result to Recordings.
object PerceptionCheck {

    const val FOLDER = "perception_eval"
    @Volatile var running = false; private set
    @Volatile var last = ""; private set

    fun folder(): File? = com.sphynx.core.Storage.dir(com.sphynx.core.StorageLayout.INPUT)?.let { File(it, FOLDER) }?.takeIf { it.isDirectory }

    /** YOLO label lines ("class x y w h") as boxes; broken lines are skipped. */
    fun parseLabels(text: String): List<PerceptionMetrics.Box> = text.lines().mapNotNull { l ->
        val f = l.trim().split(Regex("\\s+")); if (f.size < 5) return@mapNotNull null
        val n = f.take(5).map { it.toFloatOrNull() }; if (n.any { it == null }) return@mapNotNull null   // extra fields (e.g. a confidence) are allowed
        PerceptionMetrics.Box(n[0]!!.toInt(), n[1]!!, n[2]!!, n[3]!!, n[4]!!)
    }

    fun run(ctx: Context, done: (String) -> Unit) {
        if (running) { done("A perception check is already running"); return }
        val dir = folder() ?: run { done("No reviewed set: put images/, labels/ and classes.txt in Sphynx-Storage/Input/$FOLDER (reviewed boxes only)"); return }
        val det = com.sphynx.vision.ObjectDetector
        if (!det.ready) { done("Load the minimap detector first"); return }
        running = true
        Thread {
            val msg = try { measure(ctx, dir, det) } catch (t: Throwable) { Diag.error("Perception check", t); "Perception check failed: ${t.message}" }
            last = msg; running = false; done(msg)
        }.apply { name = "perception-check" }.start()
    }

    private fun measure(ctx: Context, dir: File, det: com.sphynx.vision.YoloDetector): String {
        val classes = File(dir, "classes.txt").takeIf { it.isFile }?.readLines()?.map { it.trim() }?.filter { it.isNotEmpty() }
            ?: return "classes.txt is missing in $FOLDER"
        val imgs = File(dir, "images").listFiles()?.filter { it.name.endsWith(".png", true) || it.name.endsWith(".jpg", true) }?.sortedBy { it.name } ?: emptyList()
        if (imgs.isEmpty()) return "No pictures in $FOLDER/images"
        val pairs = ArrayList<Pair<List<PerceptionMetrics.Box>, List<PerceptionMetrics.Box>>>()
        var ms = 0L; var skipped = 0
        for (f in imgs) {
            val lf = File(File(dir, "labels"), f.nameWithoutExtension + ".txt")
            if (!lf.isFile) { skipped++; continue }
            val bmp = android.graphics.BitmapFactory.decodeFile(f.absolutePath) ?: run { skipped++; null } ?: continue
            val px = IntArray(bmp.width * bmp.height); bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            val t0 = System.currentTimeMillis()
            val found = det.detectPicture(px, bmp.width, bmp.height)
            ms += System.currentTimeMillis() - t0
            val boxes = found.mapNotNull { d -> classes.indexOfFirst { it.equals(d.label, true) }.takeIf { it >= 0 }?.let { c ->
                PerceptionMetrics.Box(c, d.cx, d.cy, d.right - d.left, d.bottom - d.top, d.score) } }
            pairs.add(parseLabels(lf.readText()) to boxes)
            bmp.recycle()
        }
        val r = PerceptionMetrics.detection(pairs)
        val (_, ece) = PerceptionMetrics.calibration(r.scored)
        val lines = r.perClass.toSortedMap().map { (c, k) -> "${classes.getOrElse(c) { "class $c" }}: precision ${PerceptionMetrics.pct(k.precision)}, recall ${PerceptionMetrics.pct(k.recall)} (${k.tp} found, ${k.fp} made up, ${k.fn} missed)" }
        val total = r.total
        val text = "Perception check on ${pairs.size} reviewed pictures" + (if (skipped > 0) " ($skipped skipped: no label or unreadable)" else "") +
            ": precision ${PerceptionMetrics.pct(total.precision)}, recall ${PerceptionMetrics.pct(total.recall)}, F1 ${PerceptionMetrics.pct(total.f1)}, " +
            "calibration error " + (if (ece.isNaN()) "-" else String.format(java.util.Locale.US, "%.3f", ece)) +
            ", ${if (pairs.isEmpty()) 0 else ms / pairs.size} ms per picture\n" + lines.joinToString("\n")
        export(ctx, text)
        Diag.info(text.lineSequence().first())
        return text
    }

    private fun export(ctx: Context, text: String) {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
        val f = File(ctx.cacheDir, "diagnostics-perception-$stamp.txt")
        f.writeText(text)
        try { com.sphynx.core.SessionRecorder.exportFile(ctx, f, "text/plain") } finally { f.delete() }
    }
}
