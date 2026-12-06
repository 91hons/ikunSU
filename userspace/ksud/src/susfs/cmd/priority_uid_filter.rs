//! SUSFS priority UID filtering.
//!
//! The manager sends a comma-separated package list; the kernel resolves the
//! packages to app UIDs from `/data/system/packages.list` and makes the
//! priority syscalls (`getpriority`/`setpriority`/`ioprio_*`) answer `-EINVAL`
//! for them.

use anyhow::Result;

use crate::susfs::abi::consts::{
    CMD_SUSFS_SET_PRIORITY_UID_FILTER, ERR_CMD_NOT_SUPPORTED, SUSFS_APP_STR_BUF_SIZE,
};
use crate::susfs::abi::{SusfsPriorityUidFilter, send};

fn alloc_priority_uid_filter() -> Box<SusfsPriorityUidFilter> {
    let mut payload = Box::<SusfsPriorityUidFilter>::new_uninit();
    // SAFETY: the allocation is correctly aligned and zero is valid for every
    // field (a byte array and an i32). Initialize in place to avoid a 64 KiB
    // temporary on the stack, including in unoptimized builds.
    unsafe {
        std::ptr::write_bytes(
            payload.as_mut_ptr().cast::<u8>(),
            0,
            std::mem::size_of::<SusfsPriorityUidFilter>(),
        );
        payload.assume_init()
    }
}

/// Replace the priority UID filter with a comma-separated package list.
///
/// The kernel rejects an empty buffer but tolerates empty comma-separated
/// entries, so an empty list is sent as `","` (an empty bitmap, i.e. "clear").
pub fn set_priority_uid_filter(package_names: &str) -> Result<()> {
    let normalized = package_names
        .split(',')
        .map(str::trim)
        .filter(|name| !name.is_empty())
        .collect::<Vec<_>>()
        .join(",");
    let normalized = if normalized.is_empty() {
        ",".to_string()
    } else {
        normalized
    };
    for name in normalized.split(',').filter(|name| !name.is_empty()) {
        anyhow::ensure!(
            name.len() <= 255
                && name != "."
                && name != ".."
                && name
                    .bytes()
                    .all(|b| b.is_ascii_alphanumeric() || b == b'.' || b == b'_'),
            "invalid package name: {name}"
        );
    }

    let bytes = normalized.as_bytes();
    if bytes.len() >= SUSFS_APP_STR_BUF_SIZE {
        anyhow::bail!(
            "package list is too long ({} bytes, maximum {})",
            bytes.len(),
            SUSFS_APP_STR_BUF_SIZE - 1
        );
    }

    let mut payload = alloc_priority_uid_filter();
    payload.err = ERR_CMD_NOT_SUPPORTED;
    payload.app_strings[..bytes.len()].copy_from_slice(bytes);

    send(
        CMD_SUSFS_SET_PRIORITY_UID_FILTER,
        payload.as_mut(),
        "set_priority_uid_filter",
    )
}
