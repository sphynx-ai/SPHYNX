package com.sphynx.universal.perception

import java.util.Locale

/**
 * PHASE 15, step V1 (WP-01): how well perception works, measured. Detection: precision, recall and F1 per class, a
 * detection counting as found when it overlaps a labelled box of its class by at least [IOU_MATCH] (each label matched at
 * most once, most confident detections first). Tracking: identity switches, phantom targets and missed targets over a
 * sequence. Calibration: reliability bins and the expected calibration error of detection confidences. Game-free and
 * pure, unit-tested.
 */
object PerceptionMetrics {

    const val IOU_MATCH = 0.5

    /** A box in image fractions (centre x, y, width, height), YOLO style. [score] = the detector's confidence (labels: 1). */
    data class Box(val cls: Int, val x: Float, val y: Float, val w: Float, val h: Float, val score: Float = 1f)

    fun iou(a: Box, b: Box): Double {
        val ax0 = a.x - a.w / 2; val ax1 = a.x + a.w / 2; val ay0 = a.y - a.h / 2; val ay1 = a.y + a.h / 2
        val bx0 = b.x - b.w / 2; val bx1 = b.x + b.w / 2; val by0 = b.y - b.h / 2; val by1 = b.y + b.h / 2
        val iw = (minOf(ax1, bx1) - maxOf(ax0, bx0)).coerceAtLeast(0f); val ih = (minOf(ay1, by1) - maxOf(ay0, by0)).coerceAtLeast(0f)
        val inter = (iw * ih).toDouble(); val union = (a.w * a.h + b.w * b.h).toDouble() - inter
        return if (union <= 0) 0.0 else inter / union
    }

    class ClassCount(var tp: Int = 0, var fp: Int = 0, var fn: Int = 0) {
        val precision: Double get() = if (tp + fp == 0) Double.NaN else tp.toDouble() / (tp + fp)
        val recall: Double get() = if (tp + fn == 0) Double.NaN else tp.toDouble() / (tp + fn)
        val f1: Double get() = if (precision.isNaN() || recall.isNaN() || precision + recall == 0.0) Double.NaN else 2 * precision * recall / (precision + recall)
    }

    /** One scored detection: its confidence and whether it matched a label (for calibration). */
    data class Scored(val score: Float, val correct: Boolean)

    class Detection(val perClass: Map<Int, ClassCount>, val scored: List<Scored>, val images: Int) {
        val total: ClassCount get() = ClassCount(perClass.values.sumOf { it.tp }, perClass.values.sumOf { it.fp }, perClass.values.sumOf { it.fn })
    }

    /** Detections against labels, image by image ([images]: (labels, detections) per image). */
    fun detection(images: List<Pair<List<Box>, List<Box>>>): Detection {
        val per = HashMap<Int, ClassCount>(); val scored = ArrayList<Scored>()
        for ((labels, dets) in images) {
            val used = BooleanArray(labels.size)
            for (d in dets.sortedByDescending { it.score }) {
                var best = -1; var bestIou = IOU_MATCH
                for ((i, l) in labels.withIndex()) if (!used[i] && l.cls == d.cls) { val v = iou(l, d); if (v >= bestIou) { bestIou = v; best = i } }
                val c = per.getOrPut(d.cls) { ClassCount() }
                if (best >= 0) { used[best] = true; c.tp++; scored.add(Scored(d.score, true)) } else { c.fp++; scored.add(Scored(d.score, false)) }
            }
            for ((i, l) in labels.withIndex()) if (!used[i]) per.getOrPut(l.cls) { ClassCount() }.fn++
        }
        return Detection(per, scored, images.size)
    }

    data class Bin(val low: Double, val high: Double, val count: Int, val meanScore: Double, val accuracy: Double)

    /** Reliability bins ([bins] equal-width) and the expected calibration error: the count-weighted |accuracy - confidence|. */
    fun calibration(scored: List<Scored>, bins: Int = 10): Pair<List<Bin>, Double> {
        if (scored.isEmpty()) return emptyList<Bin>() to Double.NaN
        val out = (0 until bins).mapNotNull { b ->
            val lo = b.toDouble() / bins; val hi = (b + 1).toDouble() / bins
            val inBin = scored.filter { it.score >= lo && (it.score < hi || (b == bins - 1 && it.score <= hi)) }
            if (inBin.isEmpty()) null else Bin(lo, hi, inBin.size, inBin.map { it.score.toDouble() }.average(), inBin.count { it.correct }.toDouble() / inBin.size)
        }
        val ece = out.sumOf { it.count * kotlin.math.abs(it.accuracy - it.meanScore) } / scored.size
        return out to ece
    }

    /** Tracking over a sequence: per frame, the truth (true id → position) and the tracker's output (track id → position). */
    data class Frame(val truth: Map<String, Pair<Float, Float>>, val tracks: Map<Int, Pair<Float, Float>>)

    class Tracking(val frames: Int, val truths: Int, val matched: Int, val missed: Int, val phantoms: Int, val idSwitches: Int) {
        /** A simple multi-object tracking accuracy: 1 - (missed + phantoms + switches) / truths. */
        val mota: Double get() = if (truths == 0) Double.NaN else 1.0 - (missed + phantoms + idSwitches).toDouble() / truths
    }

    /** Matches each frame's tracks to the truth within [gate] (nearest first) and counts misses, phantoms and identity switches. */
    fun tracking(frames: List<Frame>, gate: Float): Tracking {
        val last = HashMap<String, Int>()
        var truths = 0; var matched = 0; var missed = 0; var phantoms = 0; var switches = 0
        for (f in frames) {
            truths += f.truth.size
            val free = f.tracks.toMutableMap()
            for ((tid, p) in f.truth) {
                val near = free.entries.minByOrNull { (_, q) -> kotlin.math.hypot(q.first - p.first, q.second - p.second) }
                if (near != null && kotlin.math.hypot(near.value.first - p.first, near.value.second - p.second) <= gate) {
                    matched++; free.remove(near.key)
                    last[tid]?.let { if (it != near.key) switches++ }
                    last[tid] = near.key
                } else missed++
            }
            phantoms += free.size
        }
        return Tracking(frames.size, truths, matched, missed, phantoms, switches)
    }

    fun pct(d: Double) = if (d.isNaN()) "-" else String.format(Locale.US, "%.0f%%", d * 100)
}
