// Copyright 2023, Qualcomm Innovation Center, Inc.
// SPDX-License-Identifier: BSL-1.0
package org.khronos.openxr.runtime_broker.utils

/**
 * Data corresponding to API layer of OpenXR runtime.
 *
 * Populated from table specified by path part of the content URI in runtime content provider, this
 * data is the rough equivalent of the data supported by the JSON manifest format used by the OpenXR
 * loader on other platforms.
 */
class ApiLayerData {
    /** The package name associated with the runtime this API layer belongs to */
    val packageName: String

    /**
     * Manifest format major.minor.patch version number.
     *
     * Indicated by FILE_FORMAT_VERSION column provided by runtime content provider.
     */
    val fileFormatVersion: String

    /**
     * The string used to uniquely identify this API layer to applications.
     *
     * Indicated by NAME column provided by runtime content provider.
     */
    val name: String

    /**
     * The native library directory.
     *
     * @todo This might carry the wrong ABI-specific suffix, how to fix?
     */
    val nativeLibraryDir: String

    /**
     * The filename of the .so file containing the API layer entry points.
     *
     * Indicated by SO_FILENAME column provided by runtime content provider.
     */
    val soFilename: String

    /**
     * The major.minor (but not patch) version number of the OpenXR API.
     *
     * Indicated by API_VERSION column provided by runtime content provider.
     */
    val apiVersion: String

    /**
     * The version of the API layer implemented.
     *
     * Indicated by IMPLEMENTAION_VERSION column provided by runtime content provider.
     */
    val implementationVersion: String

    /**
     * A high-level description of the API layer and its intended use.
     *
     * Indicated by DESCRIPTION column provided by runtime content provider.
     */
    val description: String

    /**
     * An environment variable used to disable the implicit API layer.
     *
     * Indicated by DISABLE_ENVIRONMENT column provided by runtime content provider.
     */
    val disable_environment: String

    /**
     * An environment variable used to enable the implicit API layer.
     *
     * Indicated by ENABLE_ENVIRONMENT column provided by runtime content provider.
     */
    val enable_environment: String

    /**
     * A system property to disable this API layer.
     *
     * Indicated by DISABLE_SYS_PROP column provided by runtime content provider.
     */
    val disable_sys_prop: String

    /**
     * A system property to enable this API layer.
     *
     * Indicated by ENABLE_SYS_PROP column provided by runtime content provider.
     */
    val enable_sys_prop: String

    /**
     * Flag to indicate if renaming functions exist.
     *
     * Indicated by HAS_FUNCTIONS column provided by runtime content provider.
     */
    val has_functions: String

    /**
     * Flag to indicate if API layer support any instance extensions.
     *
     * Indicated by HAS_INSTANCE_EXTENSIONS column provided by runtime content provider.
     */
    val has_instance_extensions: String

    /**
     * Constructor
     *
     * @param packageName The package name associated with the OpenXR runtime
     * @param fileFormatVersion Manifest format major.minor.patch version number
     * @param name String used to uniquely identify this API layer
     * @param nativeLibraryDir Full path to the directory containing the .so file
     * @param soFilename The filename of the .so file containing the runtime entry points
     * @param apiVersion The major.minor version of OpenXR API
     * @param implementationVersion The version of the API layer implemented
     * @param description High-level description of the API layer and its intended use
     * @param disable_environment An environment variable used to disable the implicit API layer
     * @param enable_environment An environment variable used to enable the implicit API layer
     * @param disable_sys_prop A system property to disable implicit API layer
     * @param enable_sys_prop A system property to enable implicit API layer
     * @param has_functions Flag to indicate if renaming functions exist
     * @param has_instance_extensions Flag to indicate if API layer support any instance extensions
     */
    constructor(
        packageName: String,
        fileFormatVersion: String,
        name: String,
        nativeLibraryDir: String,
        soFilename: String,
        apiVersion: String,
        implementationVersion: String,
        description: String,
        disable_environment: String,
        enable_environment: String,
        disable_sys_prop: String,
        enable_sys_prop: String,
        has_functions: String,
        has_instance_extensions: String,
    ) {
        this.packageName = packageName
        this.fileFormatVersion = fileFormatVersion
        this.name = name
        this.nativeLibraryDir = nativeLibraryDir
        this.soFilename = soFilename
        this.apiVersion = apiVersion
        this.implementationVersion = implementationVersion
        this.description = description
        this.disable_environment = disable_environment
        this.enable_environment = enable_environment
        this.disable_sys_prop = disable_sys_prop
        this.enable_sys_prop = enable_sys_prop
        this.has_functions = has_functions
        this.has_instance_extensions = has_instance_extensions
    }
}
