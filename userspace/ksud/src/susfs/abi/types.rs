//! `#[repr(C)]` payloads mirroring the r7 kernel ABI.
//!
//! Field order, types and sizes must match the kernel declarations exactly:
//! the syscall passes the struct by raw pointer and the kernel writes `err`
//! back at the same offset. The r7 kernel asserts the same numbers with
//! `BUILD_BUG_ON` in `susfs_abi_layout_check()`; the assertions at the bottom
//! of this file are the userspace half of that trip wire.

use std::mem::{offset_of, size_of};

use super::consts::{
    NEW_UTS_LEN, SUSFS_APP_STR_BUF_SIZE, SUSFS_ENABLED_FEATURES_SIZE,
    SUSFS_FAKE_CMDLINE_OR_BOOTCONFIG_SIZE, SUSFS_MAX_LEN_PATHNAME, SUSFS_MAX_VARIANT_BUFSIZE,
    SUSFS_MAX_VERSION_BUFSIZE,
};

#[repr(C)]
pub struct SusfsVersion {
    pub susfs_version: [u8; SUSFS_MAX_VERSION_BUFSIZE],
    pub err: i32,
}

#[repr(C)]
pub struct SusfsFeatures {
    pub enabled_features: [u8; SUSFS_ENABLED_FEATURES_SIZE],
    pub err: i32,
}

#[repr(C)]
pub struct SusfsVariant {
    pub susfs_variant: [u8; SUSFS_MAX_VARIANT_BUFSIZE],
    pub err: i32,
}

#[repr(C)]
pub struct SusfsUname {
    pub release: [u8; NEW_UTS_LEN + 1],
    pub version: [u8; NEW_UTS_LEN + 1],
    pub err: i32,
}

#[repr(C)]
pub struct SusfsLog {
    pub enabled: bool,
    pub err: i32,
}

#[repr(C)]
pub struct SusfsAvcLogSpoofing {
    pub enabled: bool,
    pub err: i32,
}

#[repr(C)]
pub struct SusfsHideSusMnts {
    pub enabled: bool,
    pub err: i32,
}

#[repr(C)]
pub struct SusfsOpenRedirect {
    pub target_pathname: [u8; SUSFS_MAX_LEN_PATHNAME],
    pub redirected_pathname: [u8; SUSFS_MAX_LEN_PATHNAME],
    pub uid_scheme: u32,
    pub err: i32,
}

#[repr(C)]
pub struct SusfsKstat {
    /// `int is_statically` in the header; the kernel dispatches on the command
    /// id, the field is kept for ABI compatibility.
    pub is_statically: i32,
    pub target_ino: u64,
    pub target_pathname: [u8; SUSFS_MAX_LEN_PATHNAME],
    pub spoofed_ino: u64,
    pub spoofed_dev: u64,
    pub spoofed_nlink: u32,
    /// `long long spoofed_size`.
    pub spoofed_size: i64,
    pub spoofed_atime_tv_sec: i64,
    pub spoofed_atime_tv_nsec: u64,
    pub spoofed_mtime_tv_sec: i64,
    pub spoofed_mtime_tv_nsec: u64,
    pub spoofed_ctime_tv_sec: i64,
    pub spoofed_ctime_tv_nsec: u64,
    /// `long long spoofed_blocks`.
    pub spoofed_blocks: i64,
    pub spoofed_blksize: i64,
    /// Bitmask of `KSTAT_SPOOF_*` (header: `int flags`).
    pub flags: u32,
    pub err: i32,
}

#[repr(C)]
pub struct SusfsMap {
    pub target_pathname: [u8; SUSFS_MAX_LEN_PATHNAME],
    pub err: i32,
}

#[repr(C)]
pub struct SusfsSusPath {
    pub target_pathname: [u8; SUSFS_MAX_LEN_PATHNAME],
    pub err: i32,
}

#[repr(C)]
pub struct SusfsPriorityUidFilter {
    pub app_strings: [u8; SUSFS_APP_STR_BUF_SIZE],
    pub err: i32,
}

#[repr(C)]
pub struct SusfsCmdlineOrBootconfig {
    pub fake_cmdline_or_bootconfig: [u8; SUSFS_FAKE_CMDLINE_OR_BOOTCONFIG_SIZE],
    pub err: i32,
}

// ── layout trip wires (aarch64 LP64 numbers from the r7 header) ──────────────

const _: () = {
    assert!(size_of::<SusfsSusPath>() == 260);
    assert!(offset_of!(SusfsSusPath, err) == 256);

    assert!(size_of::<SusfsMap>() == 260);
    assert!(offset_of!(SusfsMap, err) == 256);

    assert!(size_of::<SusfsKstat>() == 376);
    assert!(offset_of!(SusfsKstat, err) == 372);

    assert!(size_of::<SusfsUname>() == 136);
    assert!(offset_of!(SusfsUname, err) == 132);

    assert!(size_of::<SusfsLog>() == 8);
    assert!(offset_of!(SusfsLog, err) == 4);

    assert!(size_of::<SusfsAvcLogSpoofing>() == 8);
    assert!(offset_of!(SusfsAvcLogSpoofing, err) == 4);

    assert!(size_of::<SusfsHideSusMnts>() == 8);
    assert!(offset_of!(SusfsHideSusMnts, err) == 4);

    assert!(size_of::<SusfsOpenRedirect>() == 520);
    assert!(offset_of!(SusfsOpenRedirect, err) == 516);

    assert!(size_of::<SusfsCmdlineOrBootconfig>() == 8196);
    assert!(offset_of!(SusfsCmdlineOrBootconfig, err) == 8192);

    assert!(size_of::<SusfsVersion>() == 20);
    assert!(offset_of!(SusfsVersion, err) == 16);

    assert!(size_of::<SusfsVariant>() == 20);
    assert!(offset_of!(SusfsVariant, err) == 16);

    assert!(size_of::<SusfsFeatures>() == 8196);
    assert!(offset_of!(SusfsFeatures, err) == 8192);

    assert!(size_of::<SusfsPriorityUidFilter>() == 65_540);
    assert!(offset_of!(SusfsPriorityUidFilter, err) == 65_536);
};
