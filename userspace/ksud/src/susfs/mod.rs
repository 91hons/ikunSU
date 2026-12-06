//! SUSFS userspace bindings for the `susfs_guard_lkm` kernel module.
//!
//! This module has two halves:
//!
//! - the **command bridge** (`abi/` + `cmd/` + `util.rs`) — a typed Rust API
//!   over the SUSFS kernel ABI, reached through a single `reboot(2)` syscall
//!   with the magic values `KSU_INSTALL_MAGIC1` and `SUSFS_MAGIC`;
//! - the **loader** (`loader.rs`) — loads/unloads the guard LKM from the ksud
//!   assets and keeps the existing `load` / `unload` / `version` / `status` /
//!   autoload behaviour used by the boot events and the CLI.
//!
//! ```text
//! susfs/
//! ├── mod.rs    ← you are here: public re-exports only
//! ├── loader.rs ← guard LKM load/unload/autoload + version/status output
//! ├── util.rs   ← cross-command helpers (realpath / read_file / path copy)
//! ├── abi/      ← kernel ABI (consts + #[repr(C)] structs + syscall glue)
//! └── cmd/      ← one file per command family
//! ```
//!
//! The ABI baseline is upstream susfs **v2.4.0-r7**; commands that exist in
//! SukiSU-Nova but not in this ABI are deliberately not exposed.

pub mod abi;
pub mod cmd;
mod loader;
pub mod util;

pub use cmd::kstat::*;
pub use cmd::paths::*;
pub use cmd::priority_uid_filter::*;
pub use cmd::spoof::*;
pub use cmd::status::*;
pub use loader::*;
