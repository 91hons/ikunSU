//! SUSFS guard LKM control.
//!
//! The module ships inside the ksud assets as `<kmi>_susfs_guard_lkm.ko`.
//! Loading goes through [`ksuinit::load_module`], which rewrites the module
//! vermagic to the value the running kernel actually asks for, so a module
//! built against one GKI patch level still loads on a device that ships
//! another one.
//!
//! The kernel-side command ABI lives in `abi/`; this file only owns the LKM
//! lifecycle and the legacy `version` / `status` output.

use anyhow::{Context, Result, bail};
use std::ffi::CString;
use std::path::Path;

use crate::susfs::cmd::status::{try_get_susfs_variant, try_get_susfs_version};
use crate::{assets, boot_patch};

/// Kernel-side module name; also its directory under `/sys/module`.
const MODULE_NAME: &str = "susfs_guard_lkm";
const MODULE_SYSFS: &str = "/sys/module/susfs_guard_lkm";

pub fn is_loaded() -> bool {
    Path::new(MODULE_SYSFS).exists()
}

fn detect_kmi() -> Result<String> {
    boot_patch::get_current_kmi().context("failed to detect kernel KMI")
}

/// Loads the guard module, auto-detecting the KMI when `kmi` is `None`.
pub fn load(kmi: Option<&str>) -> Result<()> {
    if is_loaded() {
        println!("SUSFS guard LKM is already loaded");
        return Ok(());
    }
    let kmi = match kmi {
        Some(value) => value.to_owned(),
        None => detect_kmi()?,
    };
    let name = format!("{kmi}_susfs_guard_lkm.ko");
    let data = assets::get_asset_data(&name)
        .with_context(|| format!("SUSFS guard asset is unavailable for KMI {kmi}"))?;
    let params = CString::new("").expect("empty module params are valid");
    ksuinit::load_module(&data, &params).with_context(|| format!("failed to load {name}"))?;
    println!("Loaded SUSFS guard LKM for KMI {kmi}");
    Ok(())
}

pub fn unload() -> Result<()> {
    if !is_loaded() {
        println!("SUSFS guard LKM is not loaded");
        return Ok(());
    }
    rustix::system::delete_module(c"susfs_guard_lkm", 0)
        .context("failed to unload SUSFS guard LKM")?;
    println!("Unloaded SUSFS guard LKM");
    Ok(())
}

/// Prints `v2.4.0 (GKI-LKM)` style output.
pub fn version() -> Result<()> {
    if !is_loaded() {
        bail!("SUSFS guard LKM is not loaded");
    }
    let Some(version) = try_get_susfs_version() else {
        bail!("kernel did not answer CMD_SUSFS_SHOW_VERSION");
    };
    match try_get_susfs_variant() {
        Some(variant) => println!("{version} ({variant})"),
        None => println!("{version}"),
    }
    Ok(())
}

/// Machine readable state used by the Manager.
pub fn status() {
    let loaded = is_loaded();
    let version = if loaded {
        try_get_susfs_version().unwrap_or_default()
    } else {
        String::new()
    };
    let variant = if loaded {
        try_get_susfs_variant().unwrap_or_default()
    } else {
        String::new()
    };
    println!("loaded={loaded}");
    println!("module={MODULE_NAME}");
    println!("version={version}");
    println!("variant={variant}");
}

const AUTOLOAD_CONFIG: &str = "/data/adb/ksu/susfs.autoload";

/// Whether the guard module should be loaded on every boot.
pub fn autoload_enabled() -> bool {
    std::fs::read_to_string(AUTOLOAD_CONFIG).is_ok_and(|content| content.trim() == "1")
}

pub fn set_autoload(enabled: bool) -> Result<()> {
    let path = Path::new(AUTOLOAD_CONFIG);
    if let Some(parent) = path.parent() {
        std::fs::create_dir_all(parent).ok();
    }
    std::fs::write(path, if enabled { "1\n" } else { "0\n" })
        .with_context(|| format!("failed to write {AUTOLOAD_CONFIG}"))?;
    println!(
        "SUSFS auto-load {}",
        if enabled { "enabled" } else { "disabled" }
    );
    Ok(())
}

/// Called from the boot events: loads the module when auto-load is on.
pub fn load_if_autoload_enabled() {
    if !autoload_enabled() || is_loaded() {
        return;
    }
    if let Err(error) = load(None) {
        eprintln!("susfs auto-load failed: {error:#}");
    }
}
