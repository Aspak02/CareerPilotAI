package com.example.careerpilotai.data.local

/**
 * Clearly labelled sample data for Phase 1 UI preview only.
 * Real backend-backed listings and tracker records replace this in Phase 4.
 */
data class PreviewJob(
    val id: String,
    val title: String,
    val company: String,
    val location: String,
    val employmentType: String,
    val experienceLevel: String,
    val isRemote: Boolean,
    val isDemo: Boolean = true,
    val isSaved: Boolean = false
)

enum class PreviewApplicationStatus(val label: String) {
    SAVED("Saved"),
    APPLIED("Applied"),
    ASSESSMENT("Assessment"),
    INTERVIEW("Interview"),
    OFFER("Offer")
}

data class PreviewApplication(
    val id: String,
    val roleTitle: String,
    val companyName: String,
    val status: PreviewApplicationStatus,
    val updatedDate: String,
    val note: String
)

object PreviewSampleData {

    val sampleJobs: List<PreviewJob> = listOf(
        PreviewJob(
            id = "demo-1",
            title = "Android Developer Intern",
            company = "Northstar Labs (Demo)",
            location = "Bengaluru, India",
            employmentType = "Internship",
            experienceLevel = "Student / Fresher",
            isRemote = false,
            isSaved = true
        ),
        PreviewJob(
            id = "demo-2",
            title = "Junior Kotlin Engineer",
            company = "CivicTech Studio (Demo)",
            location = "Remote",
            employmentType = "Full-time",
            experienceLevel = "0-2 years",
            isRemote = true,
            isSaved = false
        ),
        PreviewJob(
            id = "demo-3",
            title = "Backend Node.js Intern",
            company = "Harbor Cloud Systems (Demo)",
            location = "Hybrid • Pune",
            employmentType = "Internship",
            experienceLevel = "Student / Fresher",
            isRemote = false,
            isSaved = false
        ),
        PreviewJob(
            id = "demo-4",
            title = "Associate Mobile QA Engineer",
            company = "Veritas Apps (Demo)",
            location = "Remote",
            employmentType = "Full-time",
            experienceLevel = "Fresher",
            isRemote = true,
            isSaved = true
        )
    )

    val sampleApplications: List<PreviewApplication> = listOf(
        PreviewApplication(
            id = "app-1",
            roleTitle = "Android Developer Intern",
            companyName = "Northstar Labs (Demo)",
            status = PreviewApplicationStatus.INTERVIEW,
            updatedDate = "Sample • Dec 09",
            note = "Manual entry preview: preparing Kotlin & XML basics."
        ),
        PreviewApplication(
            id = "app-2",
            roleTitle = "Junior Kotlin Engineer",
            companyName = "CivicTech Studio (Demo)",
            status = PreviewApplicationStatus.APPLIED,
            updatedDate = "Sample • Dec 07",
            note = "Applied via company careers page."
        ),
        PreviewApplication(
            id = "app-3",
            roleTitle = "Associate Mobile QA Engineer",
            companyName = "Veritas Apps (Demo)",
            status = PreviewApplicationStatus.SAVED,
            updatedDate = "Sample • Dec 05",
            note = "Saved to tailor resume first."
        )
    )

    val sampleSkills: List<String> = listOf(
        "Kotlin",
        "Android XML",
        "Material 3",
        "REST APIs",
        "SQL",
        "Git"
    )
}

