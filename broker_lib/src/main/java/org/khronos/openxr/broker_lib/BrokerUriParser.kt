// Copyright 2020, Collabora, Ltd.
// SPDX-License-Identifier: BSL-1.0
package org.khronos.openxr.broker_lib

import android.content.ContentUris
import android.content.UriMatcher
import android.net.Uri
import android.util.Log
import org.khronos.openxr.runtime_broker.utils.BrokerContract

/**
 * Helper utility for parsing runtime broker content-provider URIs.
 *
 * This stores some state to speed matching, so it is a class instead of just a free function.
 */
sealed class BrokerUriParser(private val brokerType: BrokerContract.BrokerType) {

    /**
     * Make a ParsedBrokerUri from a Uri.
     *
     * @param uri the content URI to parse.
     * @return the parsed data, or null if there was an error in parsing.
     */
    fun parse(uri: Uri): ParsedBrokerUri? {
        if (BrokerContract.CONTENT_SCHEME != uri.scheme) {
            Log.w(
                TAG,
                "URI scheme was not the expected '${BrokerContract.CONTENT_SCHEME}': ${uri.scheme}"
            )
            return null
        }
        if (uri.authority != authority) {
            Log.w(
                TAG,
                "URI authority was not the expected value ${authority}, but instead: ${uri.authority}"
            )
            return null
        }
        val segments = uri.pathSegments
        var isDir = false
        val data = ParsedBrokerUri()
        data.brokerType = brokerType
        Log.i(TAG, "uri is ${uri}")
        when (uriMatcher.match(uri)) {
            ActiveRuntimeItemCode -> data.tableType = TableType.ActiveRuntime
            ActiveRuntimeDirCode -> {
                data.tableType = TableType.ActiveRuntime
                isDir = true
            }
            RuntimeFunctionsItemCode -> data.tableType = TableType.Functions
            RuntimeFunctionsDirCode -> {
                data.tableType = TableType.Functions
                isDir = true
            }
            ImpApiLayerDirCode -> {
                data.tableType = TableType.ApiLayers
                data.layerType = BrokerContract.LayerType.ImplicitLayer
                isDir = true
            }
            ExpApiLayerDirCode -> {
                data.tableType = TableType.ApiLayers
                data.layerType = BrokerContract.LayerType.ExplicitLayer
                isDir = true
            }
            ApiLayerFunctionsItemCode -> {
                data.tableType = TableType.ApiLayerFields
                data.packageName = segments[5]
                data.layerName = segments[6]
                data.fieldName = BrokerContract.ApiLayerFieldName.Functions
            }
            ApiLayerFunctionsDirCode -> {
                data.tableType = TableType.ApiLayerFields
                data.packageName = segments[5]
                data.layerName = segments[6]
                data.fieldName = BrokerContract.ApiLayerFieldName.Functions
                isDir = true
            }
            ApiLayerInstanceExtensionsItemCode -> {
                data.tableType = TableType.ApiLayerFields
                data.packageName = segments[5]
                data.layerName = segments[6]
                data.fieldName = BrokerContract.ApiLayerFieldName.InstanceExtensions
            }
            ApiLayerInstanceExtensionsDirCode -> {
                data.tableType = TableType.ApiLayerFields
                data.packageName = segments[5]
                data.layerName = segments[6]
                data.fieldName = BrokerContract.ApiLayerFieldName.InstanceExtensions
                isDir = true
            }
            else -> {
                Log.e(TAG, "UriMatch failed")
                return null
            }
        }
        // all start /openxr/[majorver]
        try {
            data.majorVer = segments[1].toInt()
        } catch (e: NumberFormatException) {
            Log.w(TAG, "Could not parse this as a major version number: ${segments[1]}")
            return null
        }

        // all continue .../abi/[abi]
        data.abi = segments[3]

        if (!isDir) {
            data.row = ContentUris.parseId(uri).toInt()
        }
        if (data.tableType == TableType.Functions) {
            // These continue .../runtimes/[packageName] or .../api_layers/[packageName]
            data.packageName = segments[5]
        }
        return data
    }

    companion object {
        private const val ActiveRuntimeItemCode = 1
        private const val ActiveRuntimeDirCode = 2
        private const val RuntimeFunctionsItemCode = 3
        private const val RuntimeFunctionsDirCode = 4
        private const val ImpApiLayerDirCode = 5
        private const val ExpApiLayerDirCode = 6
        private const val ApiLayerFunctionsItemCode = 7
        private const val ApiLayerFunctionsDirCode = 8
        private const val ApiLayerInstanceExtensionsItemCode = 9
        private const val ApiLayerInstanceExtensionsDirCode = 10
        private const val TAG = "BrokerUriParser"
    }

    private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH)
    private val authority = BrokerContract.brokerToAuthority(brokerType)

    init {
        val runtimeBasePath =
            "/${BrokerContract.BASE_PATH}/#/${BrokerContract.ABI_PATH}/*/${BrokerContract.RUNTIMES_PATH}"
        val activeRuntimeDirPath = "${runtimeBasePath}/${BrokerContract.ActiveRuntime.TABLE_PATH}"
        uriMatcher.addURI(authority, activeRuntimeDirPath, ActiveRuntimeDirCode)
        uriMatcher.addURI(authority, "${activeRuntimeDirPath}/#", ActiveRuntimeItemCode)

        val runtimeFunctionsDirPath = "${runtimeBasePath}/*/${BrokerContract.Functions.TABLE_PATH}"
        uriMatcher.addURI(authority, runtimeFunctionsDirPath, RuntimeFunctionsItemCode)
        uriMatcher.addURI(authority, "${runtimeFunctionsDirPath}/#", RuntimeFunctionsDirCode)

        val apiLayerBasePath =
            "/${BrokerContract.BASE_PATH}/#/${BrokerContract.ABI_PATH}/*/${BrokerContract.API_LAYERS_PATH}"
        val impApiLayerDirPath = "${apiLayerBasePath}/${BrokerContract.IMP_TABLE_PATH}"
        uriMatcher.addURI(authority, impApiLayerDirPath, ImpApiLayerDirCode)
        val expApiLayerDirPath = "${apiLayerBasePath}/${BrokerContract.EXP_TABLE_PATH}"
        uriMatcher.addURI(authority, expApiLayerDirPath, ExpApiLayerDirCode)
        val apiLayerFunctionsDirPath =
            "${apiLayerBasePath}/*/*/${BrokerContract.Functions.TABLE_PATH}"
        uriMatcher.addURI(authority, apiLayerFunctionsDirPath, ApiLayerFunctionsDirCode)
        uriMatcher.addURI(authority, "${apiLayerFunctionsDirPath}/#", ApiLayerFunctionsItemCode)
        val apiLayerInstanceExtensionDirPath =
            "${apiLayerBasePath}/*/*/${BrokerContract.InstanceExtensions.TABLE_PATH}"
        uriMatcher.addURI(
            authority,
            apiLayerInstanceExtensionDirPath,
            ApiLayerInstanceExtensionsDirCode
        )
        uriMatcher.addURI(
            authority,
            "${apiLayerInstanceExtensionDirPath}/#",
            ApiLayerInstanceExtensionsItemCode
        )
    }
}

class RuntimeBrokerUriParser : BrokerUriParser(BrokerContract.BrokerType.RuntimeBroker)

class SystemRuntimeBrokerUriParser : BrokerUriParser(BrokerContract.BrokerType.SystemRuntimeBroker)
