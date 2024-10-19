// Copyright 2020, Collabora, Ltd.
// SPDX-License-Identifier: BSL-1.0
package org.khronos.openxr.broker_lib

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.util.Log
import org.khronos.openxr.runtime_broker.utils.ApiLayerData
import org.khronos.openxr.runtime_broker.utils.BrokerContract
import org.khronos.openxr.runtime_broker.utils.RuntimeChooser
import org.khronos.openxr.runtime_broker.utils.RuntimeData
import org.khronos.openxr.runtime_broker.utils.getApiLayerFromContentProvider
import org.khronos.openxr.runtime_broker.utils.getApiLayerInstanceExtensions
import org.khronos.openxr.runtime_broker.utils.getFunctionsMapFromContentProvider

/**
 * Abstract implementation of an OpenXR "Runtime Broker" content provider.
 *
 * An implementation only needs to provide an implementation of the RuntimeChooser interface and a
 * BrokerUriParser.
 */
abstract class AbstractRuntimeBroker : ContentProvider() {
    protected abstract val runtimeChooser: RuntimeChooser
    protected abstract val parser: BrokerUriParser

    /** ContentProvider interface: get mime type. */
    override fun getType(uri: Uri): String? {
        val parsed: ParsedBrokerUri =
            parser.parse(uri) ?: throw IllegalArgumentException("Could not parse URI $uri")
        return when (parsed.tableType) {
            TableType.ActiveRuntime -> makeMime(parsed.isDir, "activeRuntime")
            TableType.Functions -> makeMime(parsed.isDir, BrokerContract.Functions.TABLE_PATH)
            TableType.ApiLayers -> makeMime(parsed.isDir, "apiLayers")
            TableType.ApiLayerFields -> makeMime(parsed.isDir, "apiLayerFields")
        }
    }

    /** ContentProvider interface where the actual work is done. */
    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?
    ): Cursor? {
        require((selection == null && selectionArgs == null)) { "selection not supported" }
        require(sortOrder == null) { "sortOrder not supported" }
        val parsed: ParsedBrokerUri =
            parser.parse(uri) ?: throw IllegalArgumentException("Could not parse URI $uri")
        return when (parsed.tableType) {
            TableType.ActiveRuntime -> queryActiveRuntime(parsed, projection)
            TableType.Functions -> queryFunctions(parsed, projection)
            TableType.ApiLayers -> queryApiLayers(parsed, projection)
            TableType.ApiLayerFields -> queryApiLayerFields(parsed, projection)
        }
    }

    /** Provides the internals of query() for the activeRuntime URI. */
    private fun queryActiveRuntime(parsed: ParsedBrokerUri, projection: Array<String>?): Cursor? {
        val runtimeCursorBuilder = ActiveRuntimeCursorBuilder(null, projection!!)
        try {
            val runtime: RuntimeData? =
                runtimeChooser.getActiveRuntime(
                    context!!.applicationContext,
                    parsed.majorVer,
                    parsed.abi
                )
            // This table is allowed to have more than one row,
            // to provide multiple ways of accessing the runtime so file.
            // However, in this broker, as implemented, we still only return
            // a single row.
            // So, asking for row 0 or asking for a dir (all rows)
            // are equivalent.
            val row = parsed.row ?: 0
            if (runtime != null && row == 0) {
                Log.i(TAG, "Returning runtime: ${runtime.nativeLibraryDir}  ${runtime.soFilename}")
                runtimeCursorBuilder.addRow(0, runtime)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Caught exception in runtimeChooser: ${e.message}")
            return null
        } catch (e: NotImplementedError) {
            Log.w(TAG, "Caught NotImplementedError in runtimeChooser: ${e.message}")
            return null
        }
        return runtimeCursorBuilder.cursor
    }

    /** Provides the internals of query() for the functions URIs. */
    private fun queryFunctions(parsed: ParsedBrokerUri, projection: Array<String>?): Cursor? {
        try {
            val appContext = context?.applicationContext ?: return null
            val runtime =
                runtimeChooser.getActiveRuntime(appContext, parsed.majorVer, parsed.abi)
                    ?: return null
            if (runtime.packageName != parsed.packageName) {
                return null
            }
            val cursorBuilder = RuntimeFunctionsCursorBuilder(runtime, projection!!)
            val rowNum = parsed.row
            if (rowNum != null) {
                cursorBuilder.addRow(rowNum)
            } else {
                cursorBuilder.addAllRows()
            }
            return cursorBuilder.cursor
        } catch (e: Exception) {
            Log.w(TAG, "Caught exception in runtimeChooser: ${e.message}")
            return null
        } catch (e: NotImplementedError) {
            Log.w(TAG, "Caught NotImplementedError in runtimeChooser: ${e.message}")
            return null
        }
    }

    /** Provides the internals of query() for the API layers URI. */
    private fun queryApiLayers(parsed: ParsedBrokerUri, projection: Array<String>?): Cursor? {
        val apiLayerCursorBuilder = ApiLayerCursorBuilder(null, projection!!)
        try {
            // Better to save chosen active runtime data to avoid multiple queries.
            val runtime: RuntimeData? =
                runtimeChooser.getActiveRuntime(
                    context!!.applicationContext,
                    parsed.majorVer,
                    parsed.abi
                )
            if (runtime != null) {
                val apiLayers: MutableList<ApiLayerData>? =
                    getApiLayerFromContentProvider(
                        runtime.packageName,
                        runtime.brokerType,
                        runtime.apiLayerAuthority,
                        parsed.layerType,
                        context!!.applicationContext,
                        parsed.majorVer,
                        parsed.abi,
                    )

                for (apiLayer in apiLayers!!) {
                    Log.i(
                        TAG,
                        "Returning API layer: ${apiLayer.name} in ${apiLayer.nativeLibraryDir} ${apiLayer.soFilename}"
                    )
                    apiLayerCursorBuilder.addRow(0, apiLayer)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Caught exception in runtimeChooser: ${e.message}")
            return null
        } catch (e: NotImplementedError) {
            Log.w(TAG, "Caught NotImplementedError in runtimeChooser: ${e.message}")
            return null
        }
        return apiLayerCursorBuilder.cursor
    }

    private fun getApiLayerFunctionCursor(
        parsed: ParsedBrokerUri,
        runtime: RuntimeData,
        context: Context,
        projection: Array<String>?
    ): Cursor? {
        val functions =
            getFunctionsMapFromContentProvider(
                runtime.brokerType,
                runtime.apiLayerAuthority,
                BrokerContract.FunctionType.ApiLayerFunction,
                context,
                parsed.majorVer,
                parsed.abi,
                runtime.packageName,
                parsed.layerName
            )
        val cursorBuilder = ApiLayerFunctionsCursorBuilder(functions, projection!!)
        val rowNum = parsed.row
        if (rowNum != null) {
            cursorBuilder.addRow(rowNum)
        } else {
            cursorBuilder.addAllRows()
        }

        return cursorBuilder.cursor
    }

    private fun getApiLayerInstanceExtensionCursor(
        parsed: ParsedBrokerUri,
        runtime: RuntimeData,
        context: Context,
        projection: Array<String>?
    ): Cursor? {
        val instanceExtensions =
            getApiLayerInstanceExtensions(
                runtime.brokerType,
                runtime.apiLayerAuthority,
                context,
                parsed.majorVer,
                parsed.abi,
                runtime.packageName,
                parsed.layerName
            )
        val cursorBuilder =
            ApiLayerInstanceExtensionsCursorBuilder(instanceExtensions, projection!!)
        val rowNum = parsed.row
        if (rowNum != null) {
            cursorBuilder.addRow(rowNum)
        } else {
            cursorBuilder.addAllRows()
        }

        return cursorBuilder.cursor
    }

    /** Provides the internals of query() for the API layers functions/instance_extensions URIs. */
    private fun queryApiLayerFields(parsed: ParsedBrokerUri, projection: Array<String>?): Cursor? {
        try {
            val appContext = context?.applicationContext ?: return null
            val runtime =
                runtimeChooser.getActiveRuntime(appContext, parsed.majorVer, parsed.abi)
                    ?: return null
            if (runtime.packageName != parsed.packageName) {
                return null
            }
            if (runtime != null) {
                return when (parsed.fieldName) {
                    BrokerContract.ApiLayerFieldName.Functions ->
                        getApiLayerFunctionCursor(parsed, runtime, appContext, projection)
                    BrokerContract.ApiLayerFieldName.InstanceExtensions ->
                        getApiLayerInstanceExtensionCursor(parsed, runtime, appContext, projection)
                }
            }
            return null
        } catch (e: Exception) {
            Log.w(TAG, "Caught exception in runtimeChooser: ${e.message}")
            return null
        } catch (e: NotImplementedError) {
            Log.w(TAG, "Caught NotImplementedError in runtimeChooser: ${e.message}")
            return null
        }
    }

    /** ContentProvider interface: implemented as a no-op. */
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String>?
    ): Int {
        return 0
    }

    /** ContentProvider interface: implemented as a no-op. */
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int {
        return 0
    }

    /** ContentProvider interface: implemented as a no-op. */
    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        return null
    }

    /** ContentProvider interface: implemented as a no-op. */
    override fun onCreate(): Boolean {
        return true
    }

    companion object {
        private const val TAG: String = "AbstractRuntimeBroker"

        /** Helper used by getType. */
        private fun makeMime(isDir: Boolean, table: String): String {
            return String.format(
                "vnd.android.cursor.%s/vnd.%s.%s",
                if (isDir) "dir" else "item",
                BrokerContract.AUTHORITY,
                table
            )
        }
    }
}
