// Copyright 2023, Qualcomm Innovation Center, Inc.
// SPDX-License-Identifier: BSL-1.0
package org.khronos.openxr.broker_lib

import android.database.MatrixCursor
import android.provider.BaseColumns
import java.security.InvalidParameterException
import java.util.*
import org.khronos.openxr.broker_lib.ApiLayerInstanceExtensionsCursorBuilder.ColumnFiller
import org.khronos.openxr.runtime_broker.utils.BrokerContract.InstanceExtensions.Columns

internal class ApiLayerInstanceExtensionsCursorBuilder(
    instanceExtensions: Map<String, String>?,
    projection: Array<String>
) {
    companion object {
        private val columnFillerHashMap = HashMap<String, ColumnFiller?>()

        init {
            columnFillerHashMap[BaseColumns._ID] = ColumnFiller { item: Int, _: Entry -> item }
            columnFillerHashMap[Columns.INSTANCE_EXTENSION_NAMES] =
                ColumnFiller { _: Int, data: Entry ->
                    data.instanceExtensionName
                }
            columnFillerHashMap[Columns.INSTANCE_EXTENSION_VERSIONS] =
                ColumnFiller { _: Int, data: Entry ->
                    data.instanceExtensionVersion
                }
        }
    }

    private val columnFillers = ArrayList<ColumnFiller>()
    val cursor: MatrixCursor
    private var instanceExtensionList: List<Entry> = ArrayList()

    fun addRow(itemNum: Int) {
        if (itemNum >= instanceExtensionList.size) {
            return
        }
        val entry = instanceExtensionList[itemNum]
        val row = ArrayList<Any?>()
        for (filler in columnFillers) {
            row.add(filler.getColumnData(itemNum, entry))
        }
        cursor.addRow(row)
    }

    fun addAllRows() {
        if (instanceExtensionList.isEmpty()) {
            return
        }
        for (i in instanceExtensionList.indices) addRow(i)
    }

    private fun interface ColumnFiller {
        fun getColumnData(itemNum: Int, data: Entry): Any?
    }

    private class Entry(val instanceExtensionName: String, val instanceExtensionVersion: String)

    init {
        if (instanceExtensions != null) {
            instanceExtensionList =
                instanceExtensions.entries.map { entry: Map.Entry<String, String> ->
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
