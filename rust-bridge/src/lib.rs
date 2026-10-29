use jni::objects::{JByteArray, JClass};
use jni::sys::{jbyteArray, jint, jstring};
use jni::JNIEnv;
use lopdf::{Document, Object, ObjectId};
use std::panic::{catch_unwind, AssertUnwindSafe};

const MAX_BYTES: usize = 100_000_000;

/// Sayfa sözlüğünden başlayıp /Parent zincirinde (en çok 32 adım) /Rotate değerini arar.
fn inherited_rotate(doc: &Document, mut id: ObjectId) -> i64 {
    for _ in 0..32 {
        let dict = match doc.get_object(id).ok().and_then(|o| o.as_dict().ok()) {
            Some(d) => d,
            None => return 0,
        };
        if let Some(r) = dict.get(b"Rotate").ok().and_then(|o| o.as_i64().ok()) {
            return r;
        }
        match dict.get(b"Parent").ok().and_then(|o| o.as_reference().ok()) {
            Some(parent) => id = parent,
            None => return 0,
        }
    }
    0
}

fn process(data: Vec<u8>, op: i32, page: u32) -> Result<Vec<u8>, String> {
    if data.len() > MAX_BYTES {
        return Err("Dosya 100 MB sınırını aşıyor".into());
    }
    let mut doc = Document::load_mem(&data).map_err(|e| e.to_string())?;
    if doc.is_encrypted() {
        return Err("Şifreli PDF native yolda desteklenmiyor".into());
    }
    let count = doc.get_pages().len() as u32;
    if page == 0 || page > count {
        return Err("Geçersiz sayfa".into());
    }
    match op {
        1 => {
            if count <= 1 {
                return Err("Son sayfa silinemez".into());
            }
            doc.delete_pages(&[page]);
            doc.prune_objects();
        }
        2 => {
            let id = *doc.get_pages().get(&page).ok_or("Sayfa bulunamadı")?;
            let current = inherited_rotate(&doc, id).rem_euclid(360);
            doc.get_object_mut(id)
                .map_err(|e| e.to_string())?
                .as_dict_mut()
                .map_err(|e| e.to_string())?
                .set("Rotate", Object::Integer((current + 90) % 360));
        }
        _ => return Err("Bilinmeyen işlem".into()),
    }
    let mut output = Vec::new();
    doc.save_to(&mut output).map_err(|e| e.to_string())?;
    Ok(output)
}

/// Panikleri JVM'e sızdırmadan hataya çevirir.
fn guarded<T>(f: impl FnOnce() -> Result<T, String>) -> Result<T, String> {
    catch_unwind(AssertUnwindSafe(f)).unwrap_or_else(|_| Err("Native modülde beklenmeyen hata".into()))
}

#[no_mangle]
pub extern "system" fn Java_com_pevuPDF_PdfCraftNative_nativeEdit(
    mut env: JNIEnv,
    _class: JClass,
    input: JByteArray,
    op: jint,
    page: jint,
) -> jbyteArray {
    let result = guarded(|| {
        let bytes = env.convert_byte_array(input).map_err(|e| e.to_string())?;
        if page < 1 {
            return Err("Geçersiz sayfa".into());
        }
        process(bytes, op, page as u32)
    });
    match result {
        Ok(bytes) => env
            .byte_array_from_slice(&bytes)
            .map(|v| v.into_raw())
            .unwrap_or(std::ptr::null_mut()),
        Err(msg) => {
            let _ = env.throw_new("java/lang/IllegalArgumentException", msg);
            std::ptr::null_mut()
        }
    }
}

// Belge meta verisini JSON olarak döndürür; dosya ya da ağ erişimi yoktur.
#[no_mangle]
pub extern "system" fn Java_com_pevuPDF_PdfCraftNative_nativeInspect(
    mut env: JNIEnv,
    _class: JClass,
    input: JByteArray,
) -> jstring {
    let result = guarded(|| {
        let bytes = env.convert_byte_array(input).map_err(|e| e.to_string())?;
        if bytes.len() > MAX_BYTES {
            return Err("Dosya 100 MB sınırını aşıyor".into());
        }
        let doc = Document::load_mem(&bytes).map_err(|e| e.to_string())?;
        let pages = doc.get_pages().len();
        let version = doc.version.replace('\\', "\\\\").replace('"', "\\\"");
        Ok(format!(r#"{{"pages":{},"version":"{}","bytes":{}}}"#, pages, version, bytes.len()))
    });
    match result {
        Ok(value) => env.new_string(value).map(|v| v.into_raw()).unwrap_or(std::ptr::null_mut()),
        Err(msg) => {
            let _ = env.throw_new("java/lang/IllegalArgumentException", msg);
            std::ptr::null_mut()
        }
    }
}
