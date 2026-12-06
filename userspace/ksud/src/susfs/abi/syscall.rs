//! Low-level syscall glue.
//!
//! Every SUSFS command is dispatched through the same `reboot(2)` call:
//!
//! ```text
//! syscall(SYS_reboot,
//!         KSU_INSTALL_MAGIC1,   // magic #1
//!         SUSFS_MAGIC,          // magic #2
//!         cmd_id,               // which command to run
//!         &mut payload)         // command-specific #[repr(C)] struct
//! ```
//!
//! The kernel writes `err` back for the commands it handles. A command it does
//! not handle is not hijacked at all, so the userspace sentinel
//! [`ERR_CMD_NOT_SUPPORTED`] is what remains in the payload.

use libc::SYS_reboot;

use super::consts::{ERR_CMD_NOT_SUPPORTED, KSU_INSTALL_MAGIC1, SUSFS_MAGIC};

/// Dispatch a SUSFS command and turn a non-zero `err` into an `anyhow::Error`.
///
/// Callers must initialise `payload.err` to [`ERR_CMD_NOT_SUPPORTED`] before
/// calling: that is how "the kernel never answered" stays distinguishable from
/// a successful `0`.
pub fn send<T: HasErr>(cmd: u32, payload: &mut T, op_name: &str) -> anyhow::Result<()> {
    // The magic values and the command id are `u32` in the ABI; widen them
    // explicitly so the varargs marshalling to `c_long` never sign-extends.
    unsafe {
        libc::syscall(
            SYS_reboot,
            libc::c_long::from(KSU_INSTALL_MAGIC1),
            libc::c_long::from(SUSFS_MAGIC),
            libc::c_long::from(cmd),
            std::ptr::from_mut(payload).cast::<libc::c_void>(),
        );
    }

    let err = payload.err();
    if err == 0 {
        return Ok(());
    }
    if err == ERR_CMD_NOT_SUPPORTED {
        anyhow::bail!(
            "{op_name}: not supported by the running SUSFS kernel \
             (err={ERR_CMD_NOT_SUPPORTED}: kernel ABI < v2.4.0 or the feature is disabled)"
        );
    }
    anyhow::bail!("{op_name}: kernel returned err={err}")
}

/// Read the trailing `err` field of a SUSFS payload struct.
///
/// Kept as a trait so the implementation lives next to the struct definitions
/// and the blanket macro below covers every payload type.
pub trait HasErr {
    fn err(&self) -> i32;
}

macro_rules! impl_has_err {
    ($($t:ty),* $(,)?) => {
        $(impl HasErr for $t {
            #[inline]
            fn err(&self) -> i32 {
                self.err
            }
        })*
    };
}

impl_has_err!(
    SusfsVersion,
    SusfsFeatures,
    SusfsVariant,
    SusfsUname,
    SusfsLog,
    SusfsAvcLogSpoofing,
    SusfsHideSusMnts,
    SusfsOpenRedirect,
    SusfsKstat,
    SusfsPriorityUidFilter,
    SusfsMap,
    SusfsSusPath,
    SusfsCmdlineOrBootconfig,
);

use super::types::{
    SusfsAvcLogSpoofing, SusfsCmdlineOrBootconfig, SusfsFeatures, SusfsHideSusMnts, SusfsKstat,
    SusfsLog, SusfsMap, SusfsOpenRedirect, SusfsPriorityUidFilter, SusfsSusPath, SusfsUname,
    SusfsVariant, SusfsVersion,
};
