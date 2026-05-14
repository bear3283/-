package com.musicon.domain.model

data class GuitarChordVoicing(
    val frets: List<Int?>,   // null=muted, 0=open, 1+=fret number; index 0=6th(low E) ... 5=1st(high e)
    val fingers: List<Int?>, // 1=index, 2=middle, 3=ring, 4=pinky, null=muted/open
    val baseFret: Int = 1
) {
    val isBarre: Boolean
        get() = fingers.filterNotNull().count { it == 1 } >= 2
}
