package io.github.turhe123.plaingpacalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    private fun c(id: Long, g: String, cr: Double, n: String = "C$id") = Course(id, n, g, cr)

    @Test fun grade_points_follow_scale() {
        assertEquals(4.0, Gpa.points("A"), 0.0)
        assertEquals(3.7, Gpa.points("A-"), 0.0)
        assertEquals(1.0, Gpa.points("D"), 0.0)
        assertEquals(0.0, Gpa.points("F"), 0.0)
        assertEquals(0.0, Gpa.points("Z"), 0.0)
    }

    @Test fun gpa_is_credit_weighted() {
        assertEquals("3.50", Gpa.format(Gpa.gpa(listOf(c(1, "A", 3.0), c(2, "B", 3.0)))))
        assertEquals("3.60", Gpa.format(Gpa.gpa(listOf(c(1, "A", 4.0), c(2, "C", 1.0)))))
    }

    @Test fun gpa_without_credits_is_zero() {
        assertEquals("0.00", Gpa.format(Gpa.gpa(emptyList())))
        assertEquals(0.0, Gpa.overall(emptyList()), 0.0)
    }

    @Test fun format_handles_bad_numbers() {
        assertEquals("0.00", Gpa.format(Double.NaN))
        assertEquals("3.67", Gpa.format(11.0 / 3.0))
    }

    @Test fun credits_parsing_validates() {
        assertEquals(3.0, Gpa.parseCredits("3")!!, 0.0)
        assertEquals(1.5, Gpa.parseCredits(" 1.5 ")!!, 0.0)
        assertEquals(20.0, Gpa.parseCredits("20")!!, 0.0)
        assertNull(Gpa.parseCredits(""))
        assertNull(Gpa.parseCredits("0"))
        assertNull(Gpa.parseCredits("-2"))
        assertNull(Gpa.parseCredits("20.1"))
        assertNull(Gpa.parseCredits("99999999999999999999"))
        assertNull(Gpa.parseCredits("abc"))
        assertNull(Gpa.parseCredits("NaN"))
        assertNull(Gpa.parseCredits("Infinity"))
    }

    @Test fun empty_name_gets_numbered() {
        assertEquals("Course 1", Gpa.courseName("  ", emptyList()))
        assertEquals("Course 3", Gpa.courseName("", listOf(c(1, "A", 1.0), c(2, "A", 1.0))))
        assertEquals("Math", Gpa.courseName(" Math ", emptyList()))
    }

    @Test fun add_edit_delete_course() {
        var s = Gpa.initial()
        s = Gpa.saveCourse(s, null, "Math", "A", 3.0)
        s = Gpa.saveCourse(s, null, "English", "B", 3.0)
        assertEquals(2, Gpa.current(s).courses.size)
        val math = Gpa.current(s).courses[0]
        s = Gpa.saveCourse(s, math.id, "Math II", "C", 3.0)
        assertEquals("Math II", Gpa.current(s).courses[0].name)
        assertEquals("2.50", Gpa.format(Gpa.gpa(Gpa.current(s).courses)))
        s = Gpa.deleteCourse(s, math.id)
        assertEquals(listOf("English"), Gpa.current(s).courses.map { it.name })
        assertEquals("3.00", Gpa.format(Gpa.gpa(Gpa.current(s).courses)))
    }

    @Test fun semesters_add_select_delete() {
        var s = Gpa.initial()
        s = Gpa.saveCourse(s, null, "Math", "A", 3.0)
        val first = s.selectedId
        s = Gpa.addSemester(s, "Spring")
        assertEquals("Spring", Gpa.current(s).name)
        assertTrue(Gpa.current(s).courses.isEmpty())
        s = Gpa.saveCourse(s, null, "Art", "C", 3.0)
        assertEquals("3.00", Gpa.format(Gpa.overall(s.semesters)))
        s = Gpa.select(s, first)
        assertEquals(first, s.selectedId)
        s = Gpa.select(s, -99)
        assertEquals(first, s.selectedId)
        s = Gpa.deleteSemester(s, first)
        assertEquals("Spring", Gpa.current(s).name)
        s = Gpa.deleteSemester(s, s.selectedId)
        assertEquals(1, s.semesters.size)
        assertTrue(Gpa.current(s).courses.isEmpty())
    }

    @Test fun blank_semester_name_is_replaced() {
        val s = Gpa.addSemester(Gpa.initial(), "  ")
        assertEquals("Semester 2", Gpa.current(s).name)
    }

    @Test fun encode_decode_round_trip() {
        var s = Gpa.saveCourse(Gpa.initial(), null, "Weird;name|with\\chars\nok", "B+", 1.5)
        s = Gpa.addSemester(s, "Fall, 2025")
        assertEquals(s, Gpa.decode(Gpa.encode(s)))
    }

    @Test fun decode_malformed_gives_default() {
        assertEquals(Gpa.initial(), Gpa.decode(null))
        assertEquals(Gpa.initial(), Gpa.decode(""))
        assertEquals(1, Gpa.decode("garbage|||").semesters.size)
        assertEquals(1, Gpa.decode("S|x|y").semesters.size)
    }
}
