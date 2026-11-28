package com.sphynx.universal.coach

/**
 * PHASE 15, step V6: the player's own marks on the coach's advice (WP-05, adaptive intelligence). Each mark is
 * "helpful" or "not helpful" for one kind of advice in one match stage. The coach shows how often a kind was marked
 * helpful and moves advice the player keeps rejecting below the rest, saying so. This is counting, not learning: no
 * model is changed. Safety advice (critical urgency) is never moved down. Game-free, pure, unit-tested; kept offline.
 */
object Feedback {

    const val MIN_SAMPLES = 5           // fewer marks than this: shown, never used to reorder
    const val REJECT_BELOW = 0.3f       // helpful share below this, with enough marks: moved down

    data class Key(val kind: String, val stage: String) {
        fun text() = "$kind/$stage"
    }

    data class Stats(val helpful: Int = 0, val notHelpful: Int = 0) {
        val n get() = helpful + notHelpful
        val share: Float? get() = if (n == 0) null else helpful.toFloat() / n
        val rejected get() = n >= MIN_SAMPLES && (share ?: 1f) < REJECT_BELOW
        /** "helpful 2 of 7"; "a small sample" while there are fewer than [MIN_SAMPLES] marks. */
        fun text() = "you marked it helpful $helpful of $n" + if (n < MIN_SAMPLES) " (a small sample)" else ""
    }

    /** The marks, by key. Immutable: [mark] returns a new book. */
    class Book(val stats: Map<Key, Stats> = emptyMap()) {
        fun of(k: Key) = stats[k] ?: Stats()
        fun mark(k: Key, helpful: Boolean): Book {
            val s = of(k)
            return Book(stats + (k to if (helpful) s.copy(helpful = s.helpful + 1) else s.copy(notHelpful = s.notHelpful + 1)))
        }
        val total get() = stats.values.sumOf { it.n }

        /** One line per key, "KIND/STAGE=helpful,notHelpful" joined by ';' (stored in the settings). */
        fun encode(): String = stats.entries.sortedBy { it.key.text() }
            .joinToString(";") { (k, s) -> "${k.kind}/${k.stage}=${s.helpful},${s.notHelpful}" }

        companion object {
            fun decode(text: String?): Book {
                if (text.isNullOrBlank()) return Book()
                val m = LinkedHashMap<Key, Stats>()
                for (part in text.split(';')) {
                    val eq = part.indexOf('='); val sl = part.indexOf('/')
                    if (eq < 0 || sl < 0 || sl > eq) continue
                    val nums = part.substring(eq + 1).split(',').mapNotNull { it.trim().toIntOrNull() }
                    if (nums.size != 2 || nums.any { it < 0 }) continue
                    m[Key(part.substring(0, sl), part.substring(sl + 1, eq))] = Stats(nums[0], nums[1])
                }
                return Book(m)
            }
        }
    }

    /** One shown recommendation, after feedback: its line (with the note) and whether it was moved down. */
    data class Ranked(val rec: Recommendation, val line: String, val demoted: Boolean)

    /**
     * Reorders [recs] (already ranked by the coordinator) with the [book]: kinds the player keeps rejecting go after the
     * others, unless they are critical. Each line gets the player's marks when there are any. Order is otherwise kept.
     */
    fun rank(recs: List<Recommendation>, stage: String, book: Book): List<Ranked> {
        val ranked = recs.map { r ->
            val st = book.of(Key(r.kind.name, stage))
            val demote = st.rejected && r.urgency != Recommendation.Urgency.CRITICAL
            val note = when {
                demote -> " · moved down: ${st.text()}"
                st.n > 0 -> " · ${st.text()}"
                else -> ""
            }
            Ranked(r, r.line() + note, demote)
        }
        return ranked.filter { !it.demoted } + ranked.filter { it.demoted }
    }
}
