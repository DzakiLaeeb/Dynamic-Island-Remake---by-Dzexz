package com.akira.island.island

/** A scheduled alarm may occupy the main card only after an explicit selection. */
internal fun primaryWithPendingAlarm(acts: List<Act>, expanded: Boolean, focus: String?): Act {
    val first = acts.firstOrNull { it !is Act.AlarmA || expanded && focus == it.id } ?: Act.Idle
    val urgent = first.transient || first is Act.CallA && first.c.incoming || first is Act.TimerA && first.t.ringing
    return if (expanded && focus == Act.Idle.id && !urgent) Act.Idle else first
}

internal fun secondaryWithPendingAlarm(acts: List<Act>, primary: Act): Act? =
    acts.firstOrNull { !it.transient && it.id != primary.id }

internal fun tertiaryWithPendingAlarm(acts: List<Act>, primary: Act, secondary: Act?): Act? {
    if (secondary == null) return null
    return acts.firstOrNull { !it.transient && it.id != primary.id && it.id != secondary.id }
}

/** Keeps existing relative order of active IDs and appends newly arrived ones; urgent alerts stay first. */
internal fun reconcileActivityOrder(
    previousOrder: List<String>,
    activeIds: List<String>,
    urgentFrontId: String? = null,
): List<String> {
    val distinctActive = activeIds.distinct()
    val activeSet = distinctActive.toSet()
    val kept = previousOrder.filter { it in activeSet }
    val keptSet = kept.toSet()
    val added = distinctActive.filter { it !in keptSet }
    val merged = (kept + added).toMutableList()
    if (urgentFrontId != null) {
        val idx = merged.indexOf(urgentFrontId)
        if (idx > 0) merged.add(0, merged.removeAt(idx))
    }
    return merged
}

internal fun swapActivityOrder(
    previousOrder: List<String>,
    activeIds: List<String>,
    indexA: Int,
    indexB: Int,
): List<String> {
    val ordered = reconcileActivityOrder(previousOrder, activeIds).toMutableList()
    if (indexA in ordered.indices && indexB in ordered.indices && indexA != indexB) {
        val tmp = ordered[indexA]
        ordered[indexA] = ordered[indexB]
        ordered[indexB] = tmp
    }
    return ordered
}

internal fun cycleActivityOrder(
    previousOrder: List<String>,
    activeIds: List<String>,
): List<String> {
    val ordered = reconcileActivityOrder(previousOrder, activeIds)
    if (ordered.size <= 1) return ordered
    return ordered.drop(1) + ordered.first()
}
