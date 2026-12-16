package io.github.turhe123.plaingpacalc

import java.util.Locale

data class Course(val id: Long, val name: String, val grade: String, val credits: Double)

data class Semester(val id: Long, val name: String, val courses: List<Course>)

data class GpaState(val semesters: List<Semester>, val selectedId: Long, val nextId: Long)

object Gpa {
    val GRADES = listOf("A", "A-", "B+", "B", "B-", "C+", "C", "C-", "D", "F")
    const val MAX_CREDITS = 20.0

    private val POINTS = mapOf(
        "A" to 4.0, "A-" to 3.7, "B+" to 3.3, "B" to 3.0, "B-" to 2.7,
        "C+" to 2.3, "C" to 2.0, "C-" to 1.7, "D" to 1.0, "F" to 0.0,
    )
    private val NUMBER = Regex("""\d+\.?\d*|\.\d+""")

    fun points(grade: String): Double = POINTS[grade] ?: 0.0

    fun gpa(courses: List<Course>): Double {
        val credits = courses.sumOf { it.credits }
        if (credits <= 0.0) return 0.0
        return courses.sumOf { points(it.grade) * it.credits } / credits
    }

    fun overall(semesters: List<Semester>): Double = gpa(semesters.flatMap { it.courses })

    fun format(value: Double): String =
        if (value.isNaN() || value.isInfinite()) "0.00" else String.format(Locale.US, "%.2f", value)

    fun parseCredits(text: String): Double? {
        val t = text.trim()
        if (!NUMBER.matches(t)) return null
        val v = t.toDoubleOrNull() ?: return null
        return if (v > 0.0 && v <= MAX_CREDITS) v else null
    }

    fun courseName(input: String, existing: List<Course>): String =
        input.trim().ifEmpty { "Course ${existing.size + 1}" }

    fun initial(): GpaState = GpaState(listOf(Semester(1, "Semester 1", emptyList())), 1, 2)

    fun current(s: GpaState): Semester =
        s.semesters.firstOrNull { it.id == s.selectedId } ?: s.semesters.first()

    private fun updateCurrent(s: GpaState, f: (Semester) -> Semester): GpaState {
        val id = current(s).id
        return s.copy(selectedId = id, semesters = s.semesters.map { if (it.id == id) f(it) else it })
    }

    fun saveCourse(s: GpaState, id: Long?, name: String, grade: String, credits: Double): GpaState {
        val cur = current(s)
        return if (id != null && cur.courses.any { it.id == id }) {
            updateCurrent(s) { sem ->
                sem.copy(courses = sem.courses.map {
                    if (it.id == id) it.copy(name = courseName(name, sem.courses.filter { c -> c.id != id }), grade = grade, credits = credits) else it
                })
            }
        } else {
            val course = Course(s.nextId, courseName(name, cur.courses), grade, credits)
            updateCurrent(s.copy(nextId = s.nextId + 1)) { it.copy(courses = it.courses + course) }
        }
    }

    fun deleteCourse(s: GpaState, id: Long): GpaState =
        updateCurrent(s) { sem -> sem.copy(courses = sem.courses.filter { it.id != id }) }

    fun addSemester(s: GpaState, name: String): GpaState {
        val n = name.trim().ifEmpty { "Semester ${s.semesters.size + 1}" }
        return GpaState(s.semesters + Semester(s.nextId, n, emptyList()), s.nextId, s.nextId + 1)
    }

    fun deleteSemester(s: GpaState, id: Long): GpaState {
        val rest = s.semesters.filter { it.id != id }
        if (rest.size == s.semesters.size) return s
        if (rest.isEmpty()) {
            return GpaState(listOf(Semester(s.nextId, "Semester 1", emptyList())), s.nextId, s.nextId + 1)
        }
        val sel = if (rest.any { it.id == s.selectedId }) s.selectedId else rest.first().id
        return s.copy(semesters = rest, selectedId = sel)
    }

    fun select(s: GpaState, id: Long): GpaState =
        if (s.semesters.any { it.id == id }) s.copy(selectedId = id) else s

    private fun esc(t: String) = t.replace("\\", "\\\\").replace("|", "\\p").replace("\n", "\\n").replace("\r", "\\r")

    private fun unesc(t: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < t.length) {
            val ch = t[i]
            if (ch == '\\' && i + 1 < t.length) {
                i++
                sb.append(
                    when (t[i]) {
                        'p' -> '|'
                        'n' -> '\n'
                        'r' -> '\r'
                        else -> t[i]
                    },
                )
            } else {
                sb.append(ch)
            }
            i++
        }
        return sb.toString()
    }

    fun encode(s: GpaState): String = buildString {
        append("G|${s.selectedId}|${s.nextId}\n")
        for (sem in s.semesters) {
            append("S|${sem.id}|${esc(sem.name)}\n")
            for (c in sem.courses) append("C|${c.id}|${esc(c.name)}|${c.grade}|${c.credits}\n")
        }
    }

    fun decode(text: String?): GpaState {
        if (text.isNullOrBlank()) return initial()
        return try {
            var selected = 0L
            var next = 1L
            val sems = mutableListOf<Semester>()
            for (line in text.lines()) {
                if (line.isEmpty()) continue
                val f = line.split("|")
                when (f[0]) {
                    "G" -> { selected = f[1].toLong(); next = f[2].toLong() }
                    "S" -> sems.add(Semester(f[1].toLong(), unesc(f[2]), emptyList()))
                    "C" -> {
                        val credits = f[4].toDouble()
                        if (!(credits > 0.0 && credits <= MAX_CREDITS) || f[3] !in GRADES) continue
                        val last = sems.last()
                        sems[sems.size - 1] = last.copy(courses = last.courses + Course(f[1].toLong(), unesc(f[2]), f[3], credits))
                    }
                }
            }
            if (sems.isEmpty()) return initial()
            val maxId = (sems.map { it.id } + sems.flatMap { s -> s.courses.map { it.id } }).max()
            GpaState(sems, if (sems.any { it.id == selected }) selected else sems.first().id, maxOf(next, maxId + 1))
        } catch (e: Exception) {
            initial()
        }
    }
}
