// Copyright 2020-2021, Collabora, Ltd.
// SPDX-License-Identifier: BSL-1.0
package org.khronos.openxr.runtime_broker.utils

import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.provider.BaseColumns
import java.lang.IllegalArgumentException

object BrokerContract {
    /** The URI authority for the user-preference-controlled installable broker. */
    const val AUTHORITY = "org.khronos.openxr.runtime_broker"

    /** The URI authority for the system/vendor-provided broker. */
    const val SYSTEM_AUTHORITY = "org.khronos.openxr.system_runtime_broker"

    // path components used by multiple table types.
    const val BASE_PATH = "openxr"
    const val ABI_PATH = "abi"
    const val RUNTIMES_PATH = "runtimes"
    const val API_LAYERS_PATH = "api_layers"
    const val IMP_TABLE_PATH = "implicit"
    const val EXP_TABLE_PATH = "explicit"
    const val CONTENT_SCHEME = "content"

    fun brokerToAuthority(brokerType: BrokerType?): String {
        return when (brokerType) {
            BrokerType.RuntimeBroker -> AUTHORITY
            BrokerType.SystemRuntimeBroker -> SYSTEM_AUTHORITY
            else -> throw IllegalArgumentException()
        }
    }

    fun layerTypeToPath(layerType: LayerType?): String {
        return when (layerType) {
            LayerType.ImplicitLayer -> IMP_TABLE_PATH
            LayerType.ExplicitLayer -> EXP_TABLE_PATH
            else -> throw IllegalArgumentException()
        }
    }

    fun functionTypeToPath(functionType: FunctionType?): String {
        return when (functionType) {
            FunctionType.RuntimeFunction -> RUNTIMES_PATH
            FunctionType.ApiLayerFunction -> API_LAYERS_PATH
            else -> throw IllegalArgumentException()
        }
    }

    enum class BrokerType {
        RuntimeBroker,
        SystemRuntimeBroker
    }

    enum class LayerType {
        ImplicitLayer,
        ExplicitLayer
    }

    enum class FunctionType {
        RuntimeFunction,
        ApiLayerFunction
    }

    enum class ApiLayerFieldName {
        Functions,
        InstanceExtensions
    }

    /**
     * Contains details for the /openxr/[major_ver]/abi/[abi]/runtimes/active URI.
     *
     * This URI represents a "table" containing items corresponding to the currently active runtime.
     * Older versions of the OpenXR loader only look at the first item, later items may be provided
     * for forward compatibility.
     *
     * The policy of which runtime is chosen to be active (if more than one is installed) is left to
     * the content provider.
     *
     * No sort order is required to be honored by the content provider.
     */
    object ActiveRuntime {
        /** Final path component to this URI. */
        const val TABLE_PATH = "active"

        /**
         * Create a content URI for querying the data on the active runtime for a given major
         * version of OpenXR.
         *
         * @param brokerType The broker type (regular/installable or system) to retrieve paths for
         * @param majorVer The major version of OpenXR.
         * @param abi The Android ABI to retrieve paths for
         * @return A content URI for a single item: the active runtime.
         */
        @JvmStatic
        fun makeContentUri(brokerType: BrokerType?, majorVer: Int, abi: String?): Uri {
            val builder = Uri.Builder()
            builder
                .scheme(CONTENT_SCHEME)
                .authority(brokerToAuthority(brokerType))
                .appendPath(BASE_PATH)
                .appendPath(majorVer.toString())
                .appendPath(ABI_PATH)
                .appendPath(abi ?: Build.SUPPORTED_ABIS[0])
                .appendPath(RUNTIMES_PATH)
                .appendPath(TABLE_PATH)
            ContentUris.appendId(builder, 0)
            return builder.build()
        }

        /** Contains the constants used for provider response columns in the /active URI. */
        object Columns : BaseColumns {
            /** Constant for the PACKAGE_NAME column name containing the Android package name */
            const val PACKAGE_NAME = "package_name"

            /**
             * Constant for the NATIVE_LIB_DIR column name, containing the ABI-specific absolute
             * path to the directory containing the dynamic library to load.
             */
            const val NATIVE_LIB_DIR = "native_lib_dir"

            /**
             * Constant for the SO_FILENAME column name, containing the filename of the dynamic
             * library to load.
             */
            const val SO_FILENAME = "so_filename"

            /**
             * Constant for the HAS_FUNCTIONS column name.
             *
             * If this column contains true, you should check the /functions/ URI for that runtime.
             */
            const val HAS_FUNCTIONS = "has_functions"
        }
    }

    /**
     * Contains details for the /openxr/[major_ver]/abi/[abi]/api_layer/[layer_type] URI.
     *
     * This URI represents a "table" containing API layer, related with the currently active
     * runtime.
     *
     * No sort order is required to be honored by the content provider.
     */
    object ApiLayers {
        /**
         * Create a content URI for querying the API layer (implicit/explicit) data on the active
         * runtime for a given major version of OpenXR.
         *
         * @param brokerType The broker type (regular/installable or system) to retrieve paths for.
         * @param authority The authority to specify content provider in chosen active runtime.
         * @param layerType The layer type (implicit/explicit) to retrieve path for
         * @param majorVer The major version of OpenXR.
         * @param abi The Android ABI to retrieve paths for
         * @return A content URI for item(s): API layers related with the active runtime.
         */
        @JvmStatic
        fun makeContentUri(
            brokerType: BrokerType?,
            authority: String?,
            layerType: LayerType?,
            majorVer: Int,
            abi: String?
        ): Uri {
            val builder = Uri.Builder()
            val targetAuthority = authority ?: brokerToAuthority(brokerType)
            builder
                .scheme(CONTENT_SCHEME)
                .authority(targetAuthority)
                .appendPath(BASE_PATH)
                .appendPath(majorVer.toString())
                .appendPath(ABI_PATH)
                .appendPath(abi ?: Build.SUPPORTED_ABIS[0])
                .appendPath(API_LAYERS_PATH)
                .appendPath(layerTypeToPath(layerType))
            return builder.build()
        }

        /**
         * Contains the constants used for provider response columns in the api_layer/[layer_type]
         * URI.
         */
        object Columns : BaseColumns {
            /** Constant for the PACKAGE_NAME column name containing the Android package name */
            const val PACKAGE_NAME = "package_name"
            /**
             * Constant for the FILE_FORMAT_VERSION column name, containing manifest format
             * major.minor.patch version number. Currently only a value of 1.0.0 is supported.
             */
            const val FILE_FORMAT_VERSION = "file_format_version"

            /**
             * Constant for the NAME column name, containing the string used to uniquely identify
             * this API layer to applications.
             */
            const val NAME = "name"

            /**
             * Constant for the NATIVE_LIB_DIR column name, containing the ABI-specific absolute
             * path to the directory containing the dynamic library to load.
             */
            const val NATIVE_LIB_DIR = "native_lib_dir"

            /**
             * Constant for the SO_FILENAME column name, containing the filename of the dynamic
             * library to load.
             */
            const val SO_FILENAME = "so_filename"

            /**
             * Constant for the API_VERSION column name, containing the major.minor (but not patch)
             * version number of the OpenXR API.
             */
            const val API_VERSION = "api_version"

            /**
             * Constant for the IMPLEMENTAION_VERSION column name, containing the version of the API
             * layer implemented.
             */
            const val IMPLEMENTAION_VERSION = "implementation_version"

            /**
             * Constant for the DESCRIPTION column name, containing a high-level description of the
             * API layer and its intended use.
             */
            const val DESCRIPTION = "description"

            /**
             * Constant for the DISABLE_ENVIRONMENT column name, containing an environment variable
             * to disable implicit API layer.
             */
            const val DISABLE_ENVIRONMENT = "disable_environment"

            /**
             * Constant for the ENABLE_ENVIRONMENT column name, containing an environment variable
             * to enable implicit API layer.
             */
            const val ENABLE_ENVIRONMENT = "enable_environment"

            /**
             * Constant for the DISABLE_SYS_PROP column name, containing a system property to
             * disable implicit API layer.
             */
            const val DISABLE_SYS_PROP = "disable_sys_prop"

            /**
             * Constant for the ENABLE_SYS_PROP column name, containing a system property to enable
             * implicit API layer.
             */
            const val ENABLE_SYS_PROP = "enable_sys_prop"

            /**
             * Constant for the HAS_FUNCTIONS column name.
             *
             * If this column contains true, you should check the /functions/ URI for that API
             * layer.
             */
            const val HAS_FUNCTIONS = "has_functions"

            /**
             * Constant for the HAS_INSTANCE_EXTENSIONS column name.
             *
             * If this column contains true, you should check the /instance_extensions/ URI for that
             * API layer.
             */
            const val HAS_INSTANCE_EXTENSIONS = "has_instance_extensions"
        }
    }

    /**
     * Contains details for the /openxr/[major_ver]/abi/[abi]/runtimes/[package]/functions URI or
     * /openxr/[major_ver]/abi/[abi]/api_layers/[package]/[layer_name]/functions URI.
     *
     * This URI is for package-specific function name remapping. Since this is an optional field in
     * the corresponding JSON manifests for OpenXR, it is optional here as well. If the active
     * runtime contains "true" in its "has_functions" column, then this table must exist and be
     * queryable.
     *
     * No sort order is required to be honored by the content provider.
     */
    object Functions {
        /** Final path component to this URI. */
        const val TABLE_PATH = "functions"

        /**
         * Create a content URI for querying all rows of the function remapping data for a given
         * runtime package and major version of OpenXR.
         *
         * @param brokerType The broker type (regular/installable or system) to retrieve paths for.
         * @param authority The authority to specify content provider in chosen active runtime.
         * @param functionType The function type (runtime function or API layer function) to retrive
         *   path for.
         * @param majorVer The major version of OpenXR.
         * @param abi The ABI to query.
         * @param packageName The package name of the runtime.
         * @param layerName The target API layer name.
         * @return A content URI for the entire table: the function remapping for that runtime.
         */
        @JvmStatic
        fun makeContentUri(
            brokerType: BrokerType?,
            authority: String?,
            functionType: FunctionType?,
            majorVer: Int,
            abi: String?,
            packageName: String?,
            layerName: String?
        ): Uri {
            val builder = Uri.Builder()
            val targetAuthority = authority ?: brokerToAuthority(brokerType)
            builder
                .scheme(CONTENT_SCHEME)
                .authority(targetAuthority)
                .appendPath(BASE_PATH)
                .appendPath(majorVer.toString())
                .appendPath(ABI_PATH)
                .appendPath(abi ?: Build.SUPPORTED_ABIS[0])
                .appendPath(functionTypeToPath(functionType))
                .appendPath(packageName)
            if (functionType == FunctionType.ApiLayerFunction) {
                builder.appendPath(layerName)
            }
            builder.appendPath(TABLE_PATH)
            return builder.build()
        }

        /** Contains the constants used for provider response columns in the .../functions URI. */
        object Columns : BaseColumns {
            /**
             * Constant for the FUNCTION_NAME column name, containing the function name as found in
             * the specification documents.
             */
            const val FUNCTION_NAME = "function_name"

            /**
             * Constant for the SYMBOL_NAME column name, containing the symbol to load from the
             * dynamic library.
             */
            const val SYMBOL_NAME = "symbol_name"
        }
    }

    /**
     * Contains details for the /openxr/[major_ver]/abi/[abi]/api_layers/[package]/[layer_name]/
     * instance_extensions URI.
     *
     * This URI is for package-specific instance extensions supported by API layer. Since this is an
     * optional field in the corresponding JSON manifests for OpenXR, it is optional here as well.
     * If the API layer contains "true" in its "has_instance_extensions" column, then this table
     * must exist and be queryable.
     *
     * No sort order is required to be honored by the content provider.
     */
    object InstanceExtensions {
        /** Final path component to this URI. */
        const val TABLE_PATH = "instance_extensions"

        /**
         * Create a content URI for querying all rows of the supported instance extensions for a
         * given runtime package and API layer.
         *
         * @param brokerType The broker type (regular/installable or system) to retrieve paths for.
         * @param authority The authority to identify content provider in specific runtime.
         * @param majorVer The major version of OpenXR.
         * @param packageName The package name of the runtime.
         * @param layerName The target API layer name .
         * @param abi The ABI to query.
         * @return A content URI for the entire table: the function remapping for that runtime.
         */
        @JvmStatic
        fun makeContentUri(
            brokerType: BrokerType?,
            authority: String?,
            majorVer: Int,
            packageName: String?,
            layerName: String?,
            abi: String?
        ): Uri {
            val builder = Uri.Builder()
            val targetAuthority = authority ?: brokerToAuthority(brokerType)
            builder
                .scheme(CONTENT_SCHEME)
                .authority(targetAuthority)
                .appendPath(BASE_PATH)
                .appendPath(majorVer.toString())
                .appendPath(ABI_PATH)
                .appendPath(abi ?: Build.SUPPORTED_ABIS[0])
                .appendPath(API_LAYERS_PATH)
                .appendPath(packageName)
                .appendPath(layerName)
                .appendPath(TABLE_PATH)
            return builder.build()
        }

        /** Contains the constants used for provider response columns in the .../functions URI. */
        object Columns : BaseColumns {
            /**
             * Constant for the INSTANCE_EXTENSION_NAMES column name, containing the instance
             * extension name as found in the specification documents.
             */
            const val INSTANCE_EXTENSION_NAMES = "instance_extension_names"

            /**
             * Constant for the INSTANCE_EXTENSION_VERSIONS column name, containing the instance
             * extension version to load from the dynamic library.
             */
            const val INSTANCE_EXTENSION_VERSIONS = "instance_extension_versions"
        }
    }
}
