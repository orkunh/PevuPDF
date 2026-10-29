package com.pevuPDF.data

fun printPageIndices(ranges: List<Pair<Int, Int>>, count: Int): List<Int> {
    require(count > 0)
    return ranges.flatMap { (start, end) ->
        val first = start.coerceAtLeast(0)
        val last = end.coerceAtMost(count - 1)
        if (first > last) emptyList() else (first..last).toList()
    }.distinct().sorted()
}
