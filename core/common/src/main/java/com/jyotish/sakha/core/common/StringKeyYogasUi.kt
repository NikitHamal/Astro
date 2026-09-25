package com.jyotish.sakha.core.common

/**
 * Labels the rebuilt Yogas screen needed and the old string tables did not
 * have in a usable form.
 *
 * The existing yoga labels were written for a layout that set them inline —
 * `YOGA_HOUSES_LABEL` is literally "Houses:" — so reusing them inside a field
 * label or a data row printed the colon twice. These are the same words
 * without the punctuation of the layout they were born in.
 */
enum class StringKeyYogasUi(
    override val en: String,
    override val ne: String
) : StringKeyInterface {

    YOGAS_HOUSES("Houses involved", "संलग्न भावहरू"),
    YOGAS_ACTIVATION("Active during", "सक्रिय हुने अवधि"),
    YOGAS_CLASSICAL_NAME("Classical name", "शास्त्रीय नाम"),
    YOGAS_WHAT_IT_MEANS("What it means", "यसको अर्थ"),
    YOGAS_CATEGORY("Category", "वर्ग"),
    YOGAS_SORTED_BY_STRENGTH("Strongest first", "बलियोदेखि क्रमैसँग"),
}
