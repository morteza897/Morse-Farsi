use jni::objects::{JClass, JString};
use jni::sys::{jboolean, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use slimt_sys::{BlockingService, TranslationModel};
use std::path::Path;
use std::sync::{Mutex, OnceLock};

struct Engine {
    service: BlockingService,
    model: TranslationModel,
}

static ENGINE: OnceLock<Mutex<Option<Engine>>> = OnceLock::new();

fn engine() -> &'static Mutex<Option<Engine>> {
    ENGINE.get_or_init(|| Mutex::new(None))
}

#[no_mangle]
pub extern "system" fn Java_com_morsefarsi_SlimtNative_nativeInitialize(
    mut env: JNIEnv,
    _class: JClass,
    model_path: JString,
    vocabulary_path: JString,
    shortlist_path: JString,
) -> jboolean {
    let result = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        let model_path: String = env.get_string(&model_path).ok()?.into();
        let vocabulary_path: String = env.get_string(&vocabulary_path).ok()?.into();
        let shortlist_path: String = env.get_string(&shortlist_path).ok()?.into();
        let model = TranslationModel::new(
            Path::new(&model_path),
            Path::new(&vocabulary_path),
            Path::new(&shortlist_path),
            None,
        ).ok()?;
        let service = BlockingService::with_workers(1, 0);
        let mut guard = engine().lock().ok()?;
        *guard = Some(Engine { service, model });
        Some(())
    }));
    match result {
        Ok(Some(())) => JNI_TRUE,
        _ => JNI_FALSE,
    }
}

#[no_mangle]
pub extern "system" fn Java_com_morsefarsi_SlimtNative_nativeTranslate(
    mut env: JNIEnv,
    _class: JClass,
    input: JString,
) -> jstring {
    let result = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        let source: String = env.get_string(&input).ok()?.into();
        let guard = engine().lock().ok()?;
        let active = guard.as_ref()?;
        let translated = active.service.translate(&active.model, &[source.as_str()]);
        translated.into_iter().next()
    }));
    match result {
        Ok(Some(text)) => env.new_string(text).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut()),
        _ => std::ptr::null_mut(),
    }
}


static ENGINE_EN_FA: OnceLock<Mutex<Option<Engine>>> = OnceLock::new();

fn reverse_engine() -> &'static Mutex<Option<Engine>> {
    ENGINE_EN_FA.get_or_init(|| Mutex::new(None))
}

#[no_mangle]
pub extern "system" fn Java_com_morsefarsi_SlimtNative_nativeInitializeEnglishToPersian(
    mut env: JNIEnv,
    _class: JClass,
    model_path: JString,
    vocabulary_path: JString,
    shortlist_path: JString,
) -> jboolean {
    let result = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        let model_path: String = env.get_string(&model_path).ok()?.into();
        let vocabulary_path: String = env.get_string(&vocabulary_path).ok()?.into();
        let shortlist_path: String = env.get_string(&shortlist_path).ok()?.into();
        let model = TranslationModel::new(
            Path::new(&model_path),
            Path::new(&vocabulary_path),
            Path::new(&shortlist_path),
            None,
        ).ok()?;
        let service = BlockingService::with_workers(1, 0);
        let mut guard = reverse_engine().lock().ok()?;
        *guard = Some(Engine { service, model });
        Some(())
    }));
    match result {
        Ok(Some(())) => JNI_TRUE,
        _ => JNI_FALSE,
    }
}

#[no_mangle]
pub extern "system" fn Java_com_morsefarsi_SlimtNative_nativeTranslateEnglishToPersian(
    mut env: JNIEnv,
    _class: JClass,
    input: JString,
) -> jstring {
    let result = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
        let source: String = env.get_string(&input).ok()?.into();
        let guard = reverse_engine().lock().ok()?;
        let active = guard.as_ref()?;
        let translated = active.service.translate(&active.model, &[source.as_str()]);
        translated.into_iter().next()
    }));
    match result {
        Ok(Some(text)) => env.new_string(text).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut()),
        _ => std::ptr::null_mut(),
    }
}
