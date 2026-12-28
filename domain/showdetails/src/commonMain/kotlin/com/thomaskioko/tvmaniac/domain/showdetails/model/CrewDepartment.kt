package com.thomaskioko.tvmaniac.domain.showdetails.model

public enum class CrewDepartment {
    Directing,
    Writing,
    Production,
}

public fun List<CrewMember>.groupByDepartment(): List<Pair<CrewDepartment, List<CrewMember>>> {
    val membersByDepartment = groupBy { it.department }
    return CrewDepartment.entries.mapNotNull { department ->
        membersByDepartment[department.name]?.let { members -> department to members }
    }
}
