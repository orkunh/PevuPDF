# All-files access declaration — Pevu PDF

Core feature: finding, opening, editing and organizing PDF documents across shared device storage and mounted storage volumes.

Android 11+: optional MANAGE_EXTERNAL_STORAGE special access, requested only after the user chooses device PDF discovery and reads the explanation. Android 8–10: READ_EXTERNAL_STORAGE runtime permission. No network permission; no document upload.

SAF remains available for individual files without broad access. It cannot enumerate all shared folders in one operation, and on Android 11+ cannot grant the shared-storage root or Download root. MediaStore does not reliably contain every PDF saved by other apps. Broad access is used only for PDF discovery and read-only opening/sharing; edits use private working copies and user-chosen export destinations. Android/data, Android/obb and private app storage are excluded.

Before Play submission: complete the All files access Permissions Declaration Form, demonstrate the device discovery button, rationale, system permission screen, PDF listing, PDF editing and denied-access fallback in the requested video. Google Play must approve this use; approval is not guaranteed. Do not submit an older SAF-only declaration for this version.

Policy: https://support.google.com/googleplay/android-developer/answer/10467955
Android behavior: https://developer.android.com/training/data-storage/manage-all-files
