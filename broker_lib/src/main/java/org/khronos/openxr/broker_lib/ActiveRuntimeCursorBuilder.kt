// Copyright 2020-2024, Collabora, Ltd.
// SPDX-License-Identifier: BSL-1.0
package org.khronos.openxr.broker_lib

import android.database.MatrixCursor
import android.provider.BaseColumns
import java.security.InvalidParameterException
import java.util.Vector
import org.khronos.openxr.runtime_broker.utils.BrokerContract.ActiveRuntime.Columns
import org.khronos.openxr.runtime_broker.utils.RuntimeData

typealias ColFiller = (Int, RuntimeData) -> Any?

internal class ActiveRuntimeCursorBuilder(
    private val runtimes: List<RuntimeData>?,
    projection: Array<String>,
) {
    companion object {
        private val columnFillerHashMap = HashMap<String, ColFiller?>()

        init {
            columnFillerHashMap[BaseColumns._ID] = ::fillColumnItem
            columnFillerHashMap[Columns.PACKAGE_NAME] = ::fillColumnPackageName
            columnFillerHashMap[Columns.NATIVE_LIB_DIR] = ::fillColumnNativeLibDir
            columnFillerHashMap[Columns.SO_FILENAME] = ::fillColumnSoFilename
            columnFillerHashMap[Columns.HAS_FUNCTIONS] = ::fillColumnHasFunction
        }

        @Suppress("UNUSED_PARAMETER")
        private fun fillColumnItem(item: Int, data: RuntimeData): Int = item

        @Suppress("UNUSED_PARAMETER")
        private fun fillColumnPackageName(item: Int, data: RuntimeData): String = data.packageName

        private fun fillColumnNativeLibDir(item: Int, data: RuntimeData): String =
            if (item == 1 && data.alternateNativeLibraryDir != null)
                data.alternateNativeLibraryDir!!
            else data.nativeLibraryDir

        @Suppress("UNUSED_PARAMETER")
        private fun fillColumnSoFilename(item: Int, data: RuntimeData): String = data.soFilename

        @Suppress("UNUSED_PARAMETER")
        private fun fillColumnHasFunction(item: Int, data: RuntimeData): Int =
            if (data.functions.isEmpty()) 0 else 1
    }

    private val columnFillers = ArrayList<ColFiller>()
    val cursor: MatrixCursor

    /**
     * If you pass itemNum = 1, you get the path using the APK path and ! instead of nativeLibDir
     */
    fun addRow(itemNum: Int, data: RuntimeData) {
        if (runtimes != null) {
            return
        }
        val row = Vector<Any?>()
        for (filler in columnFillers) {
            row.add(filler(itemNum, data))
        }
        cursor.addRow(row)
    }

    fun addAllRows(data: RuntimeData) {
        if (runtimes != null) {
            return
        }
        addRow(0, data)
        if (data.alternateNativeLibraryDir != null) {
            addRow(1, data)
        }
    }

    init {
        for (column in projection) {
            val filler =
                columnFillerHashMap.getOrDefault(column, null)
                    ?: throw InvalidParameterException("Invalid column name passed: $column")
            columnFillers.add(filler)
        }
        cursor = MatrixCursor(projection)
    }
}
