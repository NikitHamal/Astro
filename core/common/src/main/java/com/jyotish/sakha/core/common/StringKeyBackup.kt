package com.jyotish.sakha.core.common

/**
 * Backup and restore string keys (English + Nepali).
 */
enum class StringKeyBackup(override val en: String, override val ne: String) : StringKeyInterface {
    BACKUP_SECTION_TITLE("Backup & Restore", "ब्याकअप र पुनर्स्थापना"),
    BACKUP_CREATE("Create Backup", "ब्याकअप सिर्जना गर्नुहोस्"),
    BACKUP_CREATE_DESC("Save all charts, AI chats, and settings to a file", "सबै कुण्डली, AI च्याट र सेटिङहरू फाइलमा सुरक्षित गर्नुहोस्"),
    BACKUP_RESTORE("Restore Backup", "ब्याकअप पुनर्स्थापना गर्नुहोस्"),
    BACKUP_RESTORE_DESC("Import charts, AI chats, and settings from a backup file", "ब्याकअप फाइलबाट कुण्डली, AI च्याट र सेटिङहरू आयात गर्नुहोस्"),
    BACKUP_API_KEY_NOTE(
        "AI provider API keys and private auth headers are excluded from backups for security. Re-enter them in AI settings after restoring.",
        "सुरक्षाको लागि AI प्रदायक API कुञ्जी र निजी हेडरहरू ब्याकअपमा समावेश हुँदैनन्। पुनर्स्थापना पछि AI सेटिङमा पुन: प्रविष्ट गर्नुहोस्।"
    ),
    BACKUP_CREATING("Creating backup...", "ब्याकअप सिर्जना हुँदैछ..."),
    BACKUP_READING("Validating backup file...", "ब्याकअप फाइल प्रमाणित हुँदैछ..."),
    BACKUP_RESTORING("Restoring backup...", "ब्याकअप पुनर्स्थापना हुँदैछ..."),
    BACKUP_CREATED_SUCCESS(
        "Backup saved: {0} charts, {1} AI chats, {2} messages.",
        "ब्याकअप सुरक्षित भयो: {0} कुण्डली, {1} AI च्याट, {2} सन्देशहरू।"
    ),
    BACKUP_RESTORED_SUCCESS(
        "Restore complete: {0} charts, {1} AI chats, {2} messages restored. Re-enter AI provider API keys if needed.",
        "पुनर्स्थापना पूरा भयो: {0} कुण्डली, {1} AI च्याट, {2} सन्देशहरू पुनर्स्थापित भए। आवश्यक परे AI प्रदायक API कुञ्जी पुन: प्रविष्ट गर्नुहोस्।"
    ),
    BACKUP_RESTORE_DIALOG_TITLE("Restore Backup", "ब्याकअप पुनर्स्थापना"),
    BACKUP_RESTORE_SUMMARY(
        "This archive contains {0} charts, {1} AI conversations, and {2} messages.",
        "यस फाइलमा {0} कुण्डली, {1} AI संवाद र {2} सन्देशहरू छन्।"
    ),
    BACKUP_MODE_PROMPT("Choose how to restore this backup:", "यो ब्याकअप कसरी पुनर्स्थापना गर्ने छान्नुहोस्:"),
    BACKUP_MODE_MERGE("Merge with existing data", "अवस्थित डाटासँग मिलाउनुहोस्"),
    BACKUP_MODE_MERGE_DESC(
        "Keep your current charts and chats, and add records from the backup.",
        "तपाईंका हालका कुण्डली र च्याटहरू राख्नुहोस्, र ब्याकअपका विवरणहरू थप्नुहोस्।"
    ),
    BACKUP_MODE_REPLACE("Replace all data", "सबै डाटा प्रतिस्थापन गर्नुहोस्"),
    BACKUP_MODE_REPLACE_DESC(
        "Remove current charts and chats and replace them with this backup.",
        "हालका कुण्डली र च्याटहरू हटाएर यस ब्याकअपले प्रतिस्थापन गर्नुहोस्।"
    ),
    BACKUP_CONFIRM_RESTORE("Restore", "पुनर्स्थापना गर्नुहोस्"),
    BACKUP_ERROR_TITLE("Backup Error", "ब्याकअप त्रुटि"),
    BACKUP_ERROR_INVALID_JSON(
        "The selected file is not a valid JyotishSakha backup file. Existing data was not changed.",
        "चयन गरिएको फाइल मान्य ज्योतिष सखा ब्याकअप फाइल होइन। अवस्थित डाटा परिवर्तन गरिएको छैन।"
    ),
    BACKUP_ERROR_UNSUPPORTED_VERSION(
        "This backup was created by a newer version of JyotishSakha (schema v{0}). Please update the app before restoring.",
        "यो ब्याकअप ज्योतिष सखाको नयाँ संस्करण (स्किमा v{0}) बाट सिर्जना गरिएको हो। पुनर्स्थापना अघि एप अपडेट गर्नुहोस्।"
    ),
    BACKUP_ERROR_CORRUPT_DATA(
        "The backup file contains invalid or incomplete records ({0}). Existing data was not changed.",
        "ब्याकअप फाइलमा अमान्य वा अपूर्ण विवरणहरू छन् ({0})। अवस्थित डाटा परिवर्तन गरिएको छैन।"
    ),
    BACKUP_ERROR_IO(
        "Could not read or write the selected file. Please try again.",
        "चयन गरिएको फाइल पढ्न वा लेख्न सकिएन। कृपया पुन: प्रयास गर्नुहोस्।"
    )
}
