//! Rust decision core for Adjustable Mob Spawning.
//!
//! The Minecraft-specific parts (mob registry lookups, Biome spawn lists,
//! Mixin hooks, config screen) live in the Java layer. The numerical spawn
//! decisions — number of natural-spawn attempts, per-spawn group count
//! scaling, and range
//! test — are implemented here and called through JNI.

use jni::objects::JClass;
use jni::sys::{jboolean, jdouble, jint, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;

pub const ABI_VERSION: jint = 10_000;

/// Number of `spawnCategoryForChunk` attempts for one vanilla call.
/// `rate` is a multiplier in 0..5; `roll` is a uniform value in [0, 1).
pub fn spawn_attempts(rate: f64, roll: f64) -> i32 {
    if !rate.is_finite() || rate <= 0.0 {
        return 0;
    }
    let whole = rate.floor();
    let fraction = rate - whole;
    let extra = if roll < fraction { 1 } else { 0 };
    (whole as i32 + extra).clamp(0, 100)
}

/// Scale the number of mobs in one natural-spawn batch.
///
/// `multiplier == 0` means no mobs per batch. Any positive multiplier keeps
/// at least one mob, so a fractional multiplier cannot round a group down to
/// zero. Negative/non-finite values are treated as zero.
pub fn scale_spawn_count(base_count: i32, multiplier: f64) -> i32 {
    if !multiplier.is_finite() || multiplier <= 0.0 || base_count <= 0 {
        return 0;
    }
    if multiplier == 1.0 {
        return base_count;
    }
    let scaled = (base_count as f64 * multiplier).round();
    scaled.clamp(1.0, 100_000.0) as i32
}

/// Vanilla uses `distanceSquared < 128^2`; the configured range is in blocks.
pub fn in_range(distance_squared: f64, range_blocks: i32) -> bool {
    let range = range_blocks.max(0) as f64;
    distance_squared < range * range
}

#[no_mangle]
pub extern "system" fn Java_com_adjustablemobspawning_nativebridge_NativeBridge_nativeInit(
    _env: JNIEnv,
    _class: JClass,
) -> jint {
    ABI_VERSION
}

#[no_mangle]
pub extern "system" fn Java_com_adjustablemobspawning_nativebridge_NativeBridge_nativeSpawnAttempts(
    _env: JNIEnv,
    _class: JClass,
    rate: jdouble,
    roll: jdouble,
) -> jint {
    spawn_attempts(rate, roll)
}

#[no_mangle]
pub extern "system" fn Java_com_adjustablemobspawning_nativebridge_NativeBridge_nativeScaleSpawnCount(
    _env: JNIEnv,
    _class: JClass,
    base_count: jint,
    multiplier: jdouble,
) -> jint {
    scale_spawn_count(base_count, multiplier)
}

#[no_mangle]
pub extern "system" fn Java_com_adjustablemobspawning_nativebridge_NativeBridge_nativeInRange(
    _env: JNIEnv,
    _class: JClass,
    distance_squared: jdouble,
    range_blocks: jint,
) -> jboolean {
    if in_range(distance_squared, range_blocks) {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn attempts_follow_vanilla_and_multipliers() {
        assert_eq!(spawn_attempts(0.0, 0.0), 0);
        assert_eq!(spawn_attempts(1.0, 0.99), 1);
        assert_eq!(spawn_attempts(2.0, 0.99), 2);
        assert_eq!(spawn_attempts(0.5, 0.49), 1);
        assert_eq!(spawn_attempts(0.5, 0.5), 0);
        assert_eq!(spawn_attempts(1.5, 0.49), 2);
        assert_eq!(spawn_attempts(1.5, 0.5), 1);
        assert_eq!(spawn_attempts(5.0, 0.99), 5);
    }

    #[test]
    fn attempts_are_clamped_and_reject_invalid_rates() {
        assert_eq!(spawn_attempts(-1.0, 0.0), 0);
        assert_eq!(spawn_attempts(f64::NAN, 0.0), 0);
        assert_eq!(spawn_attempts(999.0, 0.0), 100);
    }

    #[test]
    fn spawn_count_scaling() {
        assert_eq!(scale_spawn_count(2, 1.0), 2);
        assert_eq!(scale_spawn_count(4, 0.5), 2);
        assert_eq!(scale_spawn_count(2, 0.5), 1);
        assert_eq!(scale_spawn_count(2, 2.0), 4);
        assert_eq!(scale_spawn_count(4, 2.0), 8);
        assert_eq!(scale_spawn_count(1, 0.25), 1);
        assert_eq!(scale_spawn_count(4, 0.0), 0);
        assert_eq!(scale_spawn_count(4, -1.0), 0);
        assert_eq!(scale_spawn_count(0, 2.0), 0);
        assert_eq!(scale_spawn_count(4, f64::NAN), 0);
    }

    #[test]
    fn range_test_matches_vanilla_square_check() {
        assert!(in_range(16383.9, 128));
        assert!(!in_range(16384.0, 128));
        assert!(in_range(63.9 * 63.9, 64));
        assert!(!in_range(64.0 * 64.0, 64));
        assert!(!in_range(0.0, 24) == false); // range 24, zero distance is inside
    }
}
