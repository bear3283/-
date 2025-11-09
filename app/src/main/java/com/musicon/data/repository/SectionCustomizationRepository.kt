package com.musicon.data.repository

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.musicon.domain.model.SectionCustomization
import com.musicon.domain.model.SectionType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SectionCustomizationRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("section_customizations", Context.MODE_PRIVATE)
    private val _customizations = MutableStateFlow(loadCustomizations())
    val customizations: Flow<List<SectionCustomization>> = _customizations.asStateFlow()

    private fun loadCustomizations(): List<SectionCustomization> {
        val json = prefs.getString("customizations", null)
        return if (json != null) {
            try {
                parseCustomizations(json)
            } catch (e: Exception) {
                SectionCustomization.getDefaults()
            }
        } else {
            SectionCustomization.getDefaults()
        }
    }

    private fun parseCustomizations(json: String): List<SectionCustomization> {
        val jsonArray = JSONArray(json)
        val list = mutableListOf<SectionCustomization>()

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            val type = SectionType.valueOf(obj.getString("type"))
            val buttonText = obj.getString("buttonText")
            val displayText = obj.getString("displayText")
            val colorInt = obj.getInt("color")

            list.add(
                SectionCustomization(
                    type = type,
                    buttonText = buttonText,
                    displayText = displayText,
                    color = Color(colorInt)
                )
            )
        }

        return list
    }

    fun saveCustomizations(customizations: List<SectionCustomization>) {
        val jsonArray = JSONArray()

        customizations.forEach { customization ->
            val obj = JSONObject().apply {
                put("type", customization.type.name)
                put("buttonText", customization.buttonText)
                put("displayText", customization.displayText)
                put("color", customization.color.toArgb())
            }
            jsonArray.put(obj)
        }

        prefs.edit().putString("customizations", jsonArray.toString()).apply()
        _customizations.value = customizations
    }

    fun getCustomization(type: SectionType): SectionCustomization? {
        return _customizations.value.find { it.type == type }
    }

    fun resetToDefaults() {
        val defaults = SectionCustomization.getDefaults()
        saveCustomizations(defaults)
    }
}
