package com.musicon.domain.model

import androidx.annotation.StringRes
import com.musicon.R

enum class PdfLayout(@StringRes val displayNameRes: Int) {
    PORTRAIT_1_COLUMN(R.string.pdf_layout_portrait),
    LANDSCAPE_2_COLUMN(R.string.pdf_layout_landscape)
}
