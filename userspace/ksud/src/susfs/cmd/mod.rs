//! High-level SUSFS commands.
//!
//! Each file wraps one family of kernel commands into typed Rust functions.
//! Public re-exports happen at `crate::susfs`.
//!
//! - [`status`] — read-only queries
//! - [`spoof`] — kernel-level spoofing setters
//! - [`paths`] — `sus_path` / `sus_map` / `open_redirect` operations
//! - [`kstat`] — `sus_kstat` operations
//! - [`priority_uid_filter`] — priority syscall UID filtering

pub mod kstat;
pub mod paths;
pub mod priority_uid_filter;
pub mod spoof;
pub mod status;
