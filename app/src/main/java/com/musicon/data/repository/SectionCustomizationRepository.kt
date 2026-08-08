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
                withMissingDefaults(parseCustomizations(json))
            } catch (e: Exception) {
                SectionCustomization.getDefaults()
            }
        } else {
            SectionCustomization.getDefaults()
        }
    }

    /** 저장된 목록에 없는 프리셋 타입은 기본값으로 보충한다. */
    private fun withMissingDefaults(saved: List<SectionCustomization>): List<SectionCustomization> {
        val presentTypes = saved.filterNot { it.isUserAdded }.map { it.type }.toSet()
        val missing = SectionCustomization.getDefaults().filter { it.type !in presentTypes }
        return saved + missing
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
            // 구버전 데이터에는 없는 필드 — 없으면 프리셋 섹션으로 취급
            val customName = if (obj.isNull("customName")) null else obj.optString("customName").ifEmpty { null }
            val order = obj.optInt("order", i)

            list.add(
                SectionCustomization(
                    type = type,
                    buttonText = buttonText,
                    displayText = displayText,
                    color = Color(colorInt),
                    customName = customName,
                    order = order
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
                put("customName", customization.customName ?: JSONObject.NULL)
                put("order", customization.order)
            }
            jsonArray.put(obj)
        }

        prefs.edit().putString("customizations", jsonArray.toString()).apply()
        _customizations.value = customizations
    }

    fun getCustomization(type: SectionType): SectionCustomization? {
        return _customizations.value.find { it.type == type && !it.isUserAdded }
    }

    /**
     * 섹션 관리에서 새 섹션을 추가한다. 이름은 사용자 추가 섹션들 사이에서 고유해야 하므로
     * 중복 시 "이름 2", "이름 3" 형태로 자동 보정한다.
     * @return 추가된 섹션 (이름이 보정되었을 수 있음)
     */
    fun addUserSection(buttonText: String, displayText: String, color: Color): SectionCustomization {
        val current = _customizations.value
        val existingNames = current.filter { it.isUserAdded }.mapNotNull { it.customName }.toSet()
        var name = displayText
        var suffix = 2
        while (name in existingNames) {
            name = "$displayText $suffix"
            suffix++
        }

        val added = SectionCustomization(
            type = SectionType.CUSTOM,
            buttonText = buttonText,
            displayText = displayText,
            color = color,
            customName = name,
            order = (current.filter { it.isUserAdded }.maxOfOrNull { it.order } ?: -1) + 1
        )
        saveCustomizations(current + added)
        return added
    }

    /** 사용자 추가 섹션 삭제. 이미 곡/콘티에 들어간 섹션 자체는 남는다(이름으로 계속 표시됨). */
    fun deleteUserSection(customization: SectionCustomization) {
        if (!customization.isUserAdded) return
        saveCustomizations(_customizations.value.filterNot { it.key == customization.key })
    }

    /** 프리셋 섹션만 기본값으로 되돌린다. 사용자가 추가한 섹션은 유지. */
    fun resetToDefaults() {
        val userAdded = _customizations.value.filter { it.isUserAdded }
        saveCustomizations(SectionCustomization.getDefaults() + userAdded)
    }
}
