package dev.mindfuldays.app.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AttitudeRepositoryTest {

    private lateinit var repository: AttitudeRepository

    @Before
    fun setUp() {
        repository = AttitudeRepository()
    }

    @Test
    fun `repository should contain exactly nine unique attitudes`() {
        val attitudes = repository.attitudes
        assertEquals(9, attitudes.size)

        val ids = attitudes.map { it.id }.toSet()
        assertEquals(9, ids.size)
        assertEquals((1..9).toSet(), ids)
    }

    @Test
    fun `repository should correctly populate mandatory attributes and resource references for all attitudes`() {
        val attitudes = repository.attitudes
        attitudes.forEach { attitude ->
            assertTrue("Attitude ID should be between 1 and 9", attitude.id in 1..9)
            assertTrue("Attitude name should not be blank", attitude.name.isNotBlank())
            assertTrue("Attitude description should not be blank", attitude.description.isNotBlank())
            assertTrue("Attitude nameRes should be valid (non-zero)", attitude.nameRes != 0)
            assertTrue("Attitude descriptionRes should be valid (non-zero)", attitude.descriptionRes != 0)
        }
    }

    @Test
    fun `repository should follow cyclic time rotation rule based on day of year`() {
        // Day 1 (January 1st): first attitude (ID 1)
        assertEquals(1, repository.getTodayAttitude(dayOfYear = 1).id)

        // Day 9: 9th attitude (ID 9)
        assertEquals(9, repository.getTodayAttitude(dayOfYear = 9).id)

        // Day 10: resets cyclically back to the first attitude (ID 1)
        assertEquals(1, repository.getTodayAttitude(dayOfYear = 10).id)

        // Last day of the year (Day 365): (365 - 1).mod(9) = 364 % 9 = 4 -> index 4 -> ID 5
        val expectedIndex = (365 - 1).mod(9)
        val expectedId = repository.attitudes[expectedIndex].id
        assertEquals(expectedId, repository.getTodayAttitude(dayOfYear = 365).id)
    }

    @Test
    fun `default getTodayAttitude call should return a valid attitude`() {
        val todayAttitude = repository.getTodayAttitude()
        assertNotNull(todayAttitude)
        assertTrue(todayAttitude.id in 1..9)
        assertTrue(todayAttitude.name.isNotBlank())
        assertTrue(todayAttitude.description.isNotBlank())
    }
}
