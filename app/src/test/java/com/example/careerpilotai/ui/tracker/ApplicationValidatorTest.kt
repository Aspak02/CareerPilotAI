package com.example.careerpilotai.ui.tracker

import com.example.careerpilotai.domain.model.ApplicationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplicationValidatorTest {

    @Test
    fun validate_validEntry_returnsValid() {
        val result = ApplicationValidator.validate(
            companyName = "Northstar Labs",
            roleTitle = "Android Intern",
            sourceUrl = "https://example.com/careers",
            appliedAt = "2026-12-09",
            status = ApplicationStatus.APPLIED
        )
        assertTrue(result.isValid)
        assertNull(result.companyError)
        assertNull(result.roleError)
        assertNull(result.urlError)
        assertNull(result.dateError)
    }

    @Test
    fun validate_invalidUrlAndDate_returnsFieldErrors() {
        val result = ApplicationValidator.validate(
            companyName = "",
            roleTitle = " ",
            sourceUrl = "ftp://not-http.example",
            appliedAt = "09-12-2026",
            status = ApplicationStatus.SAVED
        )
        assertFalse(result.isValid)
        assertEquals(ApplicationValidator.ValidationError.COMPANY_REQUIRED, result.companyError)
        assertEquals(ApplicationValidator.ValidationError.ROLE_REQUIRED, result.roleError)
        assertEquals(ApplicationValidator.ValidationError.INVALID_URL, result.urlError)
        assertEquals(ApplicationValidator.ValidationError.INVALID_DATE, result.dateError)
    }
}

