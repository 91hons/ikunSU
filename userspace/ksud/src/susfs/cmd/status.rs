//! Read-only SUSFS queries.
//!
//! These never modify kernel state; they only probe what the running kernel
//! supports and reports.

use crate::susfs::abi::consts::{
    CMD_SUSFS_SHOW_ENABLED_FEATURES, CMD_SUSFS_SHOW_VARIANT, CMD_SUSFS_SHOW_VERSION,
    ERR_CMD_NOT_SUPPORTED, SUSFS_ENABLED_FEATURES_SIZE, SUSFS_MAX_VARIANT_BUFSIZE,
    SUSFS_MAX_VERSION_BUFSIZE,
};
use crate::susfs::abi::{SusfsFeatures, SusfsVariant, SusfsVersion, send};
use crate::susfs::util::cstr_buf_to_string;

/// Query `CMD_SUSFS_SHOW_VERSION`, returning `None` when the kernel does not
/// answer (feature missing or ABI too old).
pub fn try_get_susfs_version() -> Option<String> {
    let mut cmd = SusfsVersion {
        susfs_version: [0; SUSFS_MAX_VERSION_BUFSIZE],
        err: ERR_CMD_NOT_SUPPORTED,
    };
    send(CMD_SUSFS_SHOW_VERSION, &mut cmd, "show_version").ok()?;

    let version = cstr_buf_to_string(&cmd.susfs_version);
    (!version.is_empty()).then_some(version)
}

/// Return the SUSFS version reported by the kernel, or the literal string
/// `"unsupport"` when the feature is missing or the version is malformed.
pub fn get_susfs_version() -> String {
    try_get_susfs_version().unwrap_or_else(|| "unsupport".to_string())
}

/// `true` when the kernel reports a SUSFS version (i.e. the feature is alive).
pub fn get_susfs_status() -> bool {
    get_susfs_version() != "unsupport"
}

/// Return the comma-separated list of SUSFS features enabled in the kernel.
pub fn get_susfs_features() -> String {
    let mut cmd = SusfsFeatures {
        enabled_features: [0; SUSFS_ENABLED_FEATURES_SIZE],
        err: ERR_CMD_NOT_SUPPORTED,
    };
    let _ = send(
        CMD_SUSFS_SHOW_ENABLED_FEATURES,
        &mut cmd,
        "show_enabled_features",
    );
    cstr_buf_to_string(&cmd.enabled_features)
}

/// Query `CMD_SUSFS_SHOW_VARIANT`, returning `None` when the kernel does not
/// answer.
pub fn try_get_susfs_variant() -> Option<String> {
    let mut cmd = SusfsVariant {
        susfs_variant: [0; SUSFS_MAX_VARIANT_BUFSIZE],
        err: ERR_CMD_NOT_SUPPORTED,
    };
    send(CMD_SUSFS_SHOW_VARIANT, &mut cmd, "show_variant").ok()?;

    let variant = cstr_buf_to_string(&cmd.susfs_variant);
    (!variant.is_empty()).then_some(variant)
}

/// Return the SUSFS variant string (e.g. `"GKI-LKM"`), empty when unsupported.
pub fn get_susfs_variant() -> String {
    try_get_susfs_variant().unwrap_or_default()
}

/// Identify the implementation from the kernel ABI, not visible module names.
///
/// `susfs4ksu-lkm` reports `GKI-LKM` and a `SUSFS_LKM_MODULES` line in the
/// feature list; a built-in SUSFS reports neither.
pub fn get_susfs_implementation() -> &'static str {
    if !get_susfs_status() {
        return "unsupported";
    }
    implementation_from_info(&get_susfs_variant(), &get_susfs_features())
}

fn implementation_from_info(variant: &str, features: &str) -> &'static str {
    let variant = variant.trim().to_ascii_uppercase().replace('_', "-");
    if variant.ends_with("-LKM")
        || features
            .lines()
            .any(|line| line.trim() == "SUSFS_LKM_MODULES")
    {
        return "lkm";
    }
    "builtin"
}
