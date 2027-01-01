package com.bshehhe.wantmatch.data

import org.json.JSONArray
import org.json.JSONObject

data class ImportedProduct(
    val name: String,
    val price: String,
    val note: String
)

object ProductJsonImporter {

    fun parse(json: String): List<ImportedProduct> {
        val root = json.trim()
        require(root.isNotEmpty()) { "Файл порожній." }

        val array = when (root.first()) {
            '[' -> JSONArray(root)
            '{' -> {
                val obj = JSONObject(root)
                obj.optJSONArray("products")
                    ?: throw IllegalArgumentException(
                        "Об'єкт повинен містити масив \"products\"."
                    )
            }
            else -> throw IllegalArgumentException(
                "Очікується JSON-масив або об'єкт із полем products."
            )
        }

        require(array.length() in 1..500) {
            "Файл повинен містити від 1 до 500 товарів."
        }

        return (0 until array.length()).map { index ->
            val item = array.optJSONObject(index)
                ?: throw IllegalArgumentException(
                    "Елемент ${index + 1} повинен бути об'єктом."
                )

            val nameValue = item.opt("name")
            require(nameValue is String) {
                "У товару №${index + 1} відсутня текстова назва."
            }

            val name = nameValue.trim()
            require(name.isNotEmpty()) {
                "Назва товару №${index + 1} порожня."
            }
            require(name.length <= 80) {
                "Назва товару №${index + 1} довша за 80 символів."
            }

            val priceValue = item.opt("price")
            val price = when (priceValue) {
                null, JSONObject.NULL -> ""
                is String -> priceValue.trim()
                is Number -> priceValue.toString()
                else -> throw IllegalArgumentException(
                    "Некоректна ціна товару №${index + 1}."
                )
            }.replace(',', '.')

            require(
                price.isEmpty() ||
                price.toDoubleOrNull()?.let { it.isFinite() && it >= 0.0 } == true
            ) {
                "Ціна товару №${index + 1} повинна бути невід'ємним числом."
            }

            val noteValue = item.opt("note")
                .takeUnless { it == null || it == JSONObject.NULL }
                ?: item.opt("description")

            val note = when (noteValue) {
                null, JSONObject.NULL -> ""
                is String -> noteValue.trim()
                else -> throw IllegalArgumentException(
                    "Опис товару №${index + 1} повинен бути текстом."
                )
            }

            require(note.length <= 500) {
                "Опис товару №${index + 1} довший за 500 символів."
            }

            ImportedProduct(name, price, note)
        }
    }
}
