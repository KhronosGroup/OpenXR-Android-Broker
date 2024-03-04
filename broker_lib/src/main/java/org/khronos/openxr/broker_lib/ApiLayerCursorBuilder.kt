// Copyright 2023, Qualcomm Innovation Center, Inc.
// SPDX-License-Identifier: BSL-1.0
package org.khronos.openxr.broker_lib

import android.database.MatrixCursor
import android.provider.BaseColumns
import java.security.InvalidParameterException
import java.util.*
import org.khronos.openxr.broker_lib.ApiLayerCursorBuilder.ColumnFiller
import org.khronos.openxr.runtime_broker.utils.ApiLayerData
import org.khronos.openxr.runtime_broker.utils.BrokerContract.ApiLayers.Columns

internal class ApiLayerCursorBuilder(
    private val apiLayerData: List<ApiLayerData>?,
    projection: Array<String>
) {
    companion object {
        private val columnFillerHashMap = HashMap<String, ColumnFiller?>()

        init {
            columnFillerHashMap[BaseColumns._ID] = ColumnFiller { item: Int, _: ApiLayerData ->
                item
            }
            columnFillerHashMap[Columns.PACKAGE_NAME] = ColumnFiller { _: Int, data: ApiLayerData ->
                data.packageName
            }
            columnFillerHashMap[Columns.FILE_FORMAT_VERSION] =
                ColumnFiller { _: Int, data: ApiLayerData ->
                    data.fileFormatVersion
                }
            columnFillerHashMap[Columns.NAME] = ColumnFiller { _: Int, data: ApiLayerData ->
                data.name
            }
            columnFillerHashMap[Columns.NATIVE_LIB_DIR] =
                ColumnFiller { _: Int, data: ApiLayerData ->
                    data.nativeLibraryDir
                }
            columnFillerHashMap[Columns.SO_FILENAME] = ColumnFiller { _: Int, data: ApiLayerData ->
                data.soFilename
            }
            columnFillerHashMap[Columns.API_VERSION] = ColumnFiller { _: Int, data: ApiLayerData ->
                data.apiVersion
            }
            columnFillerHashMap[Columns.IMPLEMENTAION_VERSION] =
                ColumnFiller { _: Int, data: ApiLayerData ->
                    data.implementationVersion
                }
            columnFillerHashMap[Columns.DESCRIPTION] = ColumnFiller { _: Int, data: ApiLayerData ->
                data.description
            }
            columnFillerHashMap[Columns.DISABLE_ENVIRONMENT] =
                ColumnFiller { _: Int, data: ApiLayerData ->
                    data.disable_environment
                }
            columnFillerHashMap[Columns.ENABLE_ENVIRONMENT] =
                ColumnFiller { _: Int, data: ApiLayerData ->
                    data.enable_environment
                }
            columnFillerHashMap[Columns.DISABLE_SYS_PROP] =
                ColumnFiller { _: Int, data: ApiLayerData ->
                    data.disable_sys_prop
                }
            columnFillerHashMap[Columns.ENABLE_SYS_PROP] =
                ColumnFiller { _: Int, data: ApiLayerData ->
                    data.enable_sys_prop
                }
            columnFillerHashMap[Columns.HAS_FUNCTIONS] =
                ColumnFiller { _: Int, data: ApiLayerData ->
                    data.has_functions
                }
            columnFillerHashMap[Columns.HAS_INSTANCE_EXTENSIONS] =
                ColumnFiller { _: Int, data: ApiLayerData ->
                    data.has_instance_extensions
                }
        }
    }

    private val columnFillers = ArrayList<ColumnFiller>()
    val cursor: MatrixCursor

    fun addRow(itemNum: Int, data: ApiLayerData) {
        if (apiLayerData != null) {
            return
        }
        val row = Vector<Any?>()
        for (filler in columnFillers) {
            row.add(filler.getColumnData(itemNum, data))
        }
        cursor.addRow(row)
    }

    private fun interface ColumnFiller {
        fun getColumnData(itemNum: Int, data: ApiLayerData): Any?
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
