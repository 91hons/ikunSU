//! SUSFS syscall constants.
//!
//! Every value below mirrors `kernel/susfs/susfs_abi.h` (upstream susfs
//! v2.4.0-r7). The command ids are a wire contract shared with `ksu_susfs` and
//! the kernel dispatcher: never renumber them.

/// `reboot(2)` magic #1 expected by the SUSFS kernel module.
pub const KSU_INSTALL_MAGIC1: u32 = 0xDEAD_BEEF;

/// `reboot(2)` magic #2 expected by the SUSFS kernel module.
pub const SUSFS_MAGIC: u32 = 0xFAFA_FAFA;

/// Sentinel pre-filled into every payload's `err` field.
///
/// The kernel only writes `err` back for a command it handles, so a payload
/// whose `err` is *still* `126` after the syscall was not understood (feature
/// disabled, or a kernel that predates the command).
pub const ERR_CMD_NOT_SUPPORTED: i32 = 126;

// ── buffer sizes ─────────────────────────────────────────────────────────────

/// `SUSFS_MAX_LEN_PATHNAME` — fixed size of every `*_pathname` field.
pub const SUSFS_MAX_LEN_PATHNAME: usize = 256;

/// `SUSFS_APP_STR_BUF_SIZE` — comma separated package list.
pub const SUSFS_APP_STR_BUF_SIZE: usize = 65_535;

/// `SUSFS_FAKE_CMDLINE_OR_BOOTCONFIG_SIZE` — fake cmdline payload.
pub const SUSFS_FAKE_CMDLINE_OR_BOOTCONFIG_SIZE: usize = 8192;

/// `SUSFS_ENABLED_FEATURES_SIZE` — feature list answer.
pub const SUSFS_ENABLED_FEATURES_SIZE: usize = 8192;

/// `SUSFS_MAX_VERSION_BUFSIZE`.
pub const SUSFS_MAX_VERSION_BUFSIZE: usize = 16;

/// `SUSFS_MAX_VARIANT_BUFSIZE`.
pub const SUSFS_MAX_VARIANT_BUFSIZE: usize = 16;

/// `__NEW_UTS_LEN` from `<linux/utsname.h>`; the ABI stores `NEW_UTS_LEN + 1`.
pub const NEW_UTS_LEN: usize = 64;

/// `SUSFS_VERSION_STR` of the r7 ABI baseline (the live value comes from the
/// kernel through [`CMD_SUSFS_SHOW_VERSION`]).
pub const SUSFS_VERSION_STR: &str = "v2.4.0";

/// `SUSFS_VARIANT_STR` of the r7 ABI baseline.
pub const SUSFS_VARIANT_STR: &str = "GKI-LKM";

// The ABI buffers must be able to hold the reference strings.
const _: () = assert!(SUSFS_VERSION_STR.len() < SUSFS_MAX_VERSION_BUFSIZE);
const _: () = assert!(SUSFS_VARIANT_STR.len() < SUSFS_MAX_VARIANT_BUFSIZE);

// ── command ids ──────────────────────────────────────────────────────────────

pub const CMD_SUSFS_ADD_SUS_PATH: u32 = 0x0005_5550;
pub const CMD_SUSFS_ADD_SUS_PATH_LOOP: u32 = 0x0005_5553;
pub const CMD_SUSFS_HIDE_SUS_MNTS_FOR_NON_SU_PROCS: u32 = 0x0005_5561;
pub const CMD_SUSFS_ADD_SUS_KSTAT: u32 = 0x0005_5570;
pub const CMD_SUSFS_UPDATE_SUS_KSTAT: u32 = 0x0005_5571;
pub const CMD_SUSFS_ADD_SUS_KSTAT_STATICALLY: u32 = 0x0005_5572;
pub const CMD_SUSFS_SET_UNAME: u32 = 0x0005_5590;
pub const CMD_SUSFS_ENABLE_LOG: u32 = 0x0005_55A0;
pub const CMD_SUSFS_SET_CMDLINE_OR_BOOTCONFIG: u32 = 0x0005_55B0;
pub const CMD_SUSFS_ADD_OPEN_REDIRECT: u32 = 0x0005_55C0;
pub const CMD_SUSFS_SHOW_VERSION: u32 = 0x0005_55E1;
pub const CMD_SUSFS_SHOW_ENABLED_FEATURES: u32 = 0x0005_55E2;
pub const CMD_SUSFS_SHOW_VARIANT: u32 = 0x0005_55E3;
pub const CMD_SUSFS_ENABLE_AVC_LOG_SPOOFING: u32 = 0x0006_0010;
pub const CMD_SUSFS_ADD_SUS_MAP: u32 = 0x0006_0020;
pub const CMD_SUSFS_SET_PRIORITY_UID_FILTER: u32 = 0x0006_0030;

// r7 also keeps the deprecated ids (0x55551, 0x55552, 0x55560, 0x55562,
// 0x55580, 0x555E4, 0x555F0, 0x60000) "for ABI completeness only, no handler
// wired". None of them is exposed here: sending one would be answered with
// ERR_CMD_NOT_SUPPORTED exactly like a kernel that never had the feature.

// ── sus_kstat spoof flags (struct st_susfs_sus_kstat.flags) ──────────────────
//
// r7 keeps upstream's corrected value for the ctime bit (upstream sources say
// `(1 < 8)`, which aliases the ino bit; the Rust side, like the kernel here,
// uses the intended `1 << 8`).

pub const KSTAT_SPOOF_INO: u32 = 1 << 0;
pub const KSTAT_SPOOF_DEV: u32 = 1 << 1;
pub const KSTAT_SPOOF_NLINK: u32 = 1 << 2;
pub const KSTAT_SPOOF_SIZE: u32 = 1 << 3;
pub const KSTAT_SPOOF_ATIME_TV_SEC: u32 = 1 << 4;
pub const KSTAT_SPOOF_ATIME_TV_NSEC: u32 = 1 << 5;
pub const KSTAT_SPOOF_MTIME_TV_SEC: u32 = 1 << 6;
pub const KSTAT_SPOOF_MTIME_TV_NSEC: u32 = 1 << 7;
pub const KSTAT_SPOOF_CTIME_TV_SEC: u32 = 1 << 8;
pub const KSTAT_SPOOF_CTIME_TV_NSEC: u32 = 1 << 9;
pub const KSTAT_SPOOF_BLOCKS: u32 = 1 << 10;
pub const KSTAT_SPOOF_BLKSIZE: u32 = 1 << 11;

/// Every stat member the kernel spoofs automatically when the target is
/// re-statted from the file system (`add_sus_kstat`).
pub const KSTAT_AUTO_SPOOF: u32 = KSTAT_SPOOF_INO
    | KSTAT_SPOOF_DEV
    | KSTAT_SPOOF_ATIME_TV_SEC
    | KSTAT_SPOOF_ATIME_TV_NSEC
    | KSTAT_SPOOF_MTIME_TV_SEC
    | KSTAT_SPOOF_MTIME_TV_NSEC
    | KSTAT_SPOOF_CTIME_TV_SEC
    | KSTAT_SPOOF_CTIME_TV_NSEC
    | KSTAT_SPOOF_BLOCKS
    | KSTAT_SPOOF_BLKSIZE;

/// [`KSTAT_AUTO_SPOOF`] plus `nlink`/`size`, used by `update_sus_kstat_full_clone`.
pub const KSTAT_AUTO_SPOOF_FULL_CLONE: u32 =
    KSTAT_AUTO_SPOOF | KSTAT_SPOOF_NLINK | KSTAT_SPOOF_SIZE;

// ── feature registry (enum susfs_feature) ────────────────────────────────────

/// ABI-visible numbering of the kernel's feature registry.
///
/// `CMD_SUSFS_SHOW_ENABLED_FEATURES` reports the *names* of the armed
/// features, so userspace never indexes this enum; it documents how the r7
/// kernel numbers what it arms, and the const assertions below pin the count
/// to the header.
#[allow(dead_code)]
#[repr(u32)]
#[derive(Clone, Copy, Debug, Eq, PartialEq)]
pub enum SusfsFeature {
    SusPath = 0,
    SusMount,
    SusKstat,
    SpoofUname,
    EnableLog,
    HideSyms,
    SpoofCmdline,
    OpenRedirect,
    SusMap,
    AvcSpoof,
    PriorityUidFilter,
}

/// `SUSFS_FEAT_COUNT` of the r7 header.
pub const SUSFS_FEAT_COUNT: u32 = SusfsFeature::PriorityUidFilter as u32 + 1;

const _: () = assert!(SusfsFeature::SusPath as u32 == 0);
const _: () = assert!(SusfsFeature::AvcSpoof as u32 == 9);
const _: () = assert!(SUSFS_FEAT_COUNT == 11);
