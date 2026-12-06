//! SUSFS kernel ABI.
//!
//! Magic numbers, command ids, payload struct layouts and the single
//! `SYS_reboot` syscall used to dispatch every command.
//!
//! Nothing here is part of the public command API: `crate::susfs` re-exports
//! the high-level functions from `cmd/`.

pub mod consts;
pub mod syscall;
pub mod types;

pub use consts::*;
pub use syscall::send;
pub use types::*;
