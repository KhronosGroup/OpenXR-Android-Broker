// Copyright 2023, Qualcomm Innovation Center, Inc.
// SPDX-License-Identifier: BSL-1.0
package org.khronos.openxr.broker_lib

import android.database.MatrixCursor
import android.provider.BaseColumns
import java.security.InvalidParameterException
import java.util.*
import org.khronos.openxr.broker_lib.ApiLayerFunctionsCursorBuilder.ColumnFiller
import org.khronos.openxr.runtime_broker.utils.BrokerContract.Functions.Columns

internal class ApiLayerFunctionsCursorBuilder(
    functions: Map<String, String>?,
    projection: Array<String>
) {
    companion object {
        private val columnFillerHashMap = HashMap<String, ColumnFiller?>()

        init {
            columnFillerHashMap[BaseColumns._ID] = ColumnFiller { item: Int, _: Entry -> item }
            columnFillerHashMap[Columns.FUNCTION_NAME] = ColumnFiller { _: Int, data: Entry ->
                data.functionName
            }
            columnFillerHashMap[Columns.SYMBOL_NAME] = ColumnFiller { _: Int, data: Entry ->
                data.symbolName
            }
        }
    }

    private val columnFillers = ArrayList<ColumnFiller>()
    val cursor: MatrixCursor
    private var functionsList: List<Entry> = ArrayList()

    fun addRow(itemNum: Int) {
        if (itemNum >= functionsList.size) {
            return
        }
        val entry = functionsList[itemNum]
        val row = ArrayList<Any?>()
        for (filler in columnFillers) {
            row.add(filler.getColumnData(itemNum, entry))
        }
        cursor.addRow(row)
    }

    fun addAllRows() {
        if (functionsList.isEmpty()) {
            return
        }
        for (i in functionsList.indices) addRow(i)
    }

    private fun interface ColumnFiller {
        fun getColumnData(itemNum: Int, data: Entry): Any?
    }

    private class Entry(val functionName: String, val symbolName: String)

    init {
        if (functions != null) {
            functionsList =
                functions.entries.map { entry: Map.Entry<String, String> ->
                    Entry(entry.key, entry.value)
                }
        }
        for (column in projection) {
            val filler =
                columnFillerHashMap.getOrDefault(column, null)
                    ?: throw InvalidParameterException("Invalid column name passed: $column")
            columnFillers.add(filler)
        }
        cursor = MatrixCursor(projection)
    }
}
