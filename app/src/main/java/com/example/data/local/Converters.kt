package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.Curriculum
import com.example.data.model.Priority
import com.example.data.model.QuestionFormat
import com.example.data.model.QuestionType
import org.json.JSONArray

class Converters {
    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        if (value == null) return "[]"
        val array = JSONArray()
        for (item in value) {
            array.put(item)
        }
        return array.toString()
    }

    @TypeConverter
    fun toStringList(value: String?): List<String> {
        if (value.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(value)
            val list = mutableListOf<String>()
            for (i in 0 until array.length()) {
                list.add(array.getString(i))
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromPriority(priority: Priority): String = priority.name

    @TypeConverter
    fun toPriority(value: String): Priority = try {
        Priority.valueOf(value)
    } catch (e: Exception) {
        Priority.MEDIUM
    }

    @TypeConverter
    fun fromQuestionType(type: QuestionType): String = type.name

    @TypeConverter
    fun toQuestionType(value: String): QuestionType = try {
        QuestionType.valueOf(value)
    } catch (e: Exception) {
        QuestionType.MCQ
    }

    @TypeConverter
    fun fromQuestionFormat(format: QuestionFormat): String = format.name

    @TypeConverter
    fun toQuestionFormat(value: String): QuestionFormat = try {
        QuestionFormat.valueOf(value)
    } catch (e: Exception) {
        QuestionFormat.MCQ
    }

    @TypeConverter
    fun fromCurriculum(curriculum: Curriculum): String = curriculum.name

    @TypeConverter
    fun toCurriculum(value: String): Curriculum = try {
        Curriculum.valueOf(value)
    } catch (e: Exception) {
        Curriculum.NEPAL_SEE
    }
}
