// Copyright 2020, Collabora, Ltd.
// SPDX-License-Identifier: BSL-1.0

package org.khronos.openxr.runtime_broker.utils

import android.content.Context
import android.database.Cursor
import android.util.Log

fun getFunctionsMapFromContentProvider(
    type: BrokerContract.BrokerType,
    authority: String?,
    functionType: BrokerContract.FunctionType,
    context: Context,
    majorVersion: Int,
    abi: String,
    pkg: String,
    layerName: String?
): Map<String, String> {
    val uri =
        if (functionType == BrokerContract.FunctionType.RuntimeFunction) {
            BrokerContract.Functions.makeContentUri(
                type,
                authority,
                functionType,
                majorVersion,
                abi,
                pkg,
                null
            )
        } else {
            BrokerContract.Functions.makeContentUri(
                type,
                authority,
                functionType,
                majorVersion,
                abi,
                pkg,
                layerName
            )
        }
    val projection =
        arrayOf(
            BrokerContract.Functions.Columns.FUNCTION_NAME,
            BrokerContract.Functions.Columns.SYMBOL_NAME
        )
    val cursor: Cursor =
        context.contentResolver.query(uri, projection, null, null, null) ?: return mapOf()

    val funcColumn = cursor.getColumnIndex(BrokerContract.Functions.Columns.FUNCTION_NAME)
    val symbolColumn = cursor.getColumnIndex(BrokerContract.Functions.Columns.SYMBOL_NAME)
    val map = mutableMapOf<String, String>()
    while (cursor.moveToNext()) {
        map[cursor.getString(funcColumn)] = cursor.getString(symbolColumn)
    }
    cursor.close()

    return map
}

fun getRuntimeFromContentProvider(
    type: BrokerContract.BrokerType,
    context: Context,
    majorVersion: Int,
    abi: String
): RuntimeData? {
    val projection =
        arrayOf(
            BrokerContract.ActiveRuntime.Columns.PACKAGE_NAME,
            BrokerContract.ActiveRuntime.Columns.NATIVE_LIB_DIR,
            BrokerContract.ActiveRuntime.Columns.SO_FILENAME,
            BrokerContract.ActiveRuntime.Columns.HAS_FUNCTIONS
        )

    val uri = BrokerContract.ActiveRuntime.makeContentUri(type, majorVersion, abi)
    Log.d("getRuntimeFromContentProvider", "URI: $uri")
    val cursor: Cursor =
        context.contentResolver.query(uri, projection, null, null, null) ?: return null

    if (!cursor.moveToNext()) {
        return null
    }
    val packageName =
        cursor.getString(cursor.getColumnIndex(BrokerContract.ActiveRuntime.Columns.PACKAGE_NAME))
    val nativeLibDir =
        cursor.getString(cursor.getColumnIndex(BrokerContract.ActiveRuntime.Columns.NATIVE_LIB_DIR))
    val soFilename =
        cursor.getString(cursor.getColumnIndex(BrokerContract.ActiveRuntime.Columns.SO_FILENAME))
    val hasFunctions =
        cursor.getInt(cursor.getColumnIndex(BrokerContract.ActiveRuntime.Columns.HAS_FUNCTIONS))
    val functions =
        if (hasFunctions != 0) {
            getFunctionsMapFromContentProvider(
                type,
                null,
                BrokerContract.FunctionType.RuntimeFunction,
                context,
                majorVersion,
                abi,
                packageName,
                null
            )
        } else {
            mapOf()
        }
    val data =
        RuntimeData(packageName, nativeLibDir, soFilename, majorVersion, null, functions, type)
    cursor.close()
    return data
}

fun getApiLayerInstanceExtensions(
    brokerType: BrokerContract.BrokerType,
    authority: String?,
    context: Context,
    majorVersion: Int,
    abi: String,
    packageName: String,
    layerName: String?
): Map<String, String> {
    val uri =
        BrokerContract.InstanceExtensions.makeContentUri(
            brokerType,
            authority,
            majorVersion,
            packageName,
            layerName,
            abi
        )
    val projection =
        arrayOf(
            BrokerContract.InstanceExtensions.Columns.INSTANCE_EXTENSION_NAMES,
            BrokerContract.InstanceExtensions.Columns.INSTANCE_EXTENSION_VERSIONS
        )
    val cursor: Cursor =
        context.contentResolver.query(uri, projection, null, null, null) ?: return mapOf()

    val nameColumn =
        cursor.getColumnIndex(BrokerContract.InstanceExtensions.Columns.INSTANCE_EXTENSION_NAMES)
    val versionColumn =
        cursor.getColumnIndex(BrokerContract.InstanceExtensions.Columns.INSTANCE_EXTENSION_VERSIONS)
    val map = mutableMapOf<String, String>()
    while (cursor.moveToNext()) {
        map[cursor.getString(nameColumn)] = cursor.getString(versionColumn)
    }
    cursor.close()

    return map
}

fun toApiLayerData(
    cursor: Cursor,
    brokerType: BrokerContract.BrokerType,
    authority: String?,
    context: Context,
    majorVersion: Int,
    abi: String,
    packageName: String
): ApiLayerData {
    val fileFormatVersion =
        cursor.getString(
            cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.FILE_FORMAT_VERSION)
        )
    val name = cursor.getString(cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.NAME))
    val nativeLibDir =
        cursor.getString(cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.NATIVE_LIB_DIR))
    val soFilename =
        cursor.getString(cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.SO_FILENAME))
    val apiVersion =
        cursor.getString(cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.API_VERSION))
    val implementationVersion =
        cursor.getString(
            cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.IMPLEMENTAION_VERSION)
        )
    val description =
        cursor.getString(cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.DESCRIPTION))
    val disableEnvironment =
        cursor.getString(
            cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.DISABLE_ENVIRONMENT)
        )
    val enableEnvironment =
        cursor.getString(cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.ENABLE_ENVIRONMENT))
    val disableSystemProp =
        cursor.getString(cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.DISABLE_SYS_PROP))
    val enableSystemProp =
        cursor.getString(cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.ENABLE_SYS_PROP))
    val hasInstanceExtensions =
        cursor.getString(
            cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.HAS_INSTANCE_EXTENSIONS)
        )
    val hasFunctions =
        cursor.getString(cursor.getColumnIndex(BrokerContract.ApiLayers.Columns.HAS_FUNCTIONS))
    val data =
        ApiLayerData(
            packageName,
            fileFormatVersion,
            name,
            nativeLibDir,
            soFilename,
            apiVersion,
            implementationVersion,
            description,
            disableEnvironment,
            enableEnvironment,
            disableSystemProp,
            enableSystemProp,
            hasFunctions,
            hasInstanceExtensions
        )
    return data
}

fun getApiLayerFromContentProvider(
    packageName: String,
    brokerType: BrokerContract.BrokerType,
    authority: String?,
    layerType: BrokerContract.LayerType,
    context: Context,
    majorVersion: Int,
    abi: String,
): MutableList<ApiLayerData>? {
    val projection =
        arrayOf(
            BrokerContract.ApiLayers.Columns.FILE_FORMAT_VERSION,
            BrokerContract.ApiLayers.Columns.NAME,
            BrokerContract.ApiLayers.Columns.NATIVE_LIB_DIR,
            BrokerContract.ApiLayers.Columns.SO_FILENAME,
            BrokerContract.ApiLayers.Columns.API_VERSION,
            BrokerContract.ApiLayers.Columns.IMPLEMENTAION_VERSION,
            BrokerContract.ApiLayers.Columns.DESCRIPTION,
            BrokerContract.ApiLayers.Columns.DISABLE_ENVIRONMENT,
            BrokerContract.ApiLayers.Columns.ENABLE_ENVIRONMENT,
            BrokerContract.ApiLayers.Columns.DISABLE_SYS_PROP,
            BrokerContract.ApiLayers.Columns.ENABLE_SYS_PROP,
            BrokerContract.ApiLayers.Columns.HAS_FUNCTIONS,
            BrokerContract.ApiLayers.Columns.HAS_INSTANCE_EXTENSIONS
        )

    val uri =
        BrokerContract.ApiLayers.makeContentUri(brokerType, authority, layerType, majorVersion, abi)
    val cursor: Cursor =
        context.contentResolver.query(uri, projection, null, null, null) ?: return null

    val apiLayerData: MutableList<ApiLayerData> = mutableListOf<ApiLayerData>()
    if (cursor.moveToNext()) {
        do {
            apiLayerData.add(
                toApiLayerData(
                    cursor,
                    brokerType,
                    authority,
                    context,
                    majorVersion,
                    abi,
                    packageName
                )
            )
        } while (cursor.moveToNext())
    }

    cursor.close()

    return apiLayerData ?: mutableListOf()
}
