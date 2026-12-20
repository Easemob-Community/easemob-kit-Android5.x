package io.github.easemobcommunity.emkit.ui.compose

import android.os.Build
import io.github.easemobcommunity.emkit.catalog.User
import java.nio.charset.Charset

/**
 * 通讯录右侧索引栏标准字母序列（A–Z 及 #）。
 */
val CONTACT_INDEX_LETTERS: List<String> = listOf(
    "A", "B", "C", "D", "E", "F", "G",
    "H", "I", "J", "K", "L", "M", "N",
    "O", "P", "Q", "R", "S", "T",
    "U", "V", "W", "X", "Y", "Z", "#"
)

/**
 * 通讯录按首字母分组后的分区数据结构。
 *
 * @property letter 分组大写字母（A–Z 或 #）
 * @property contacts 当前分组内已排序的联系人列表
 */
data class ContactSection(
    // 分组标题字母
    val letter: String,
    // 分组下的联系人列表
    val contacts: List<User>
)

/**
 * 通讯录中文拼音首字母与 A–Z / # 分组排序工具。
 * - API 29+ 优先使用系统 `android.icu.text.Transliterator("Han-Latin; Latin-ASCII")`；
 * - 低版本（minSdk 21..28）与 JVM 单元测试环境自动回退到 GB2312 一级汉字区间首字母表与常用多音字映射表；
 * - 英文取首字母大写 A–Z，数字与特殊符号归入 `#`。
 */
object ContactIndexHelper {

    /**
     * GB2312 一级汉字（3755 字，按拼音严格升序排列）23 个拼音首字母区位起始码点。
     * 注意：GB2312 拼音体系中无 I、U、V 声母。
     */
    private val GB2312_BOUNDARIES: IntArray = intArrayOf(
        // A（啊 1601）
        0xB0A1,
        // B（芭 1637）
        0xB0C5,
        // C（擦 1833）
        0xB2C1,
        // D（搭 2078）
        0xB4EE,
        // E（蛾 2274）
        0xB6EA,
        // F（发 2302）
        0xB7A2,
        // G（噶 2433）
        0xB8C1,
        // H（哈 2594）
        0xB9FE,
        // J（击 2787）
        0xBBF7,
        // K（喀 3106）
        0xBFA6,
        // L（垃 3212）
        0xC0AC,
        // M（妈 3472）
        0xC2E8,
        // N（拿 3635）
        0xC4C3,
        // O（哦 3722）
        0xC5B6,
        // P（啪 3730）
        0xC5BE,
        // Q（期 3858）
        0xC6DA,
        // R（然 4027）
        0xC8BB,
        // S（撒 4086）
        0xC8F6,
        // T（塌 4390）
        0xCBFA,
        // W（挖 4558）
        0xCDDA,
        // X（昔 4684）
        0xCEF4,
        // Y（压 4925）
        0xD1B9,
        // Z（匝 5249）
        0xD4D1
    )

    /** 与 [GB2312_BOUNDARIES] 一一对应的拼音首字母表 */
    private val GB2312_LETTERS: CharArray = charArrayOf(
        'A', 'B', 'C', 'D', 'E', 'F', 'G',
        'H', 'J', 'K', 'L', 'M', 'N', 'O',
        'P', 'Q', 'R', 'S', 'T', 'W', 'X',
        'Y', 'Z'
    )

    /**
     * 常见姓氏多音字、常用字与部分二级汉字首字母精准映射表（优先于区间表与兜底无 GBK 场景）。
     */
    private val COMMON_HAN_MAP: Map<Char, String> = mapOf(
        // 常见测试与高频姓氏/人名首字
        '阿' to "A", '安' to "A", '艾' to "A",
        '白' to "B", '包' to "B", '毕' to "B",
        '陈' to "C", '程' to "C", '蔡' to "C", '曹' to "C", '崔' to "C", '常' to "C", '长' to "C", '重' to "C",
        '杜' to "D", '丁' to "D", '邓' to "D", '董' to "D", '戴' to "D", '段' to "D", '窦' to "D",
        '鄂' to "E",
        '方' to "F", '冯' to "F", '范' to "F", '傅' to "F", '付' to "F", '费' to "F",
        '高' to "G", '郭' to "G", '顾' to "G", '龚' to "G", '葛' to "G", '耿' to "G", '关' to "G",
        '黄' to "H", '何' to "H", '胡' to "H", '韩' to "H", '侯' to "H", '郝' to "H", '贺' to "H", '洪' to "H",
        '金' to "J", '姜' to "J", '蒋' to "J", '贾' to "J", '江' to "J", '季' to "J", '靳' to "J",
        '孔' to "K", '康' to "K", '柯' to "K",
        '林' to "L", '李' to "L", '刘' to "L", '罗' to "L", '梁' to "L", '吕' to "L", '陆' to "L", '卢' to "L", '廖' to "L", '雷' to "L", '赖' to "L", '黎' to "L",
        '马' to "M", '毛' to "M", '孟' to "M", '莫' to "M", '梅' to "M", '缪' to "M",
        '牛' to "N", '倪' to "N", '宁' to "N", '聂' to "N", '乜' to "N",
        '欧' to "O", '区' to "O",
        '彭' to "P", '潘' to "P", '庞' to "P", '裴' to "P", '蒲' to "P", '繁' to "P",
        '钱' to "Q", '秦' to "Q", '邱' to "Q", '乔' to "Q", '齐' to "Q", '戚' to "Q", '仇' to "Q", '茜' to "Q",
        '任' to "R", '阮' to "R", '饶' to "R",
        '苏' to "S", '孙' to "S", '宋' to "S", '沈' to "S", '石' to "S", '史' to "S", '邵' to "S", '施' to "S", '单' to "S", '盛' to "S",
        '唐' to "T", '田' to "T", '谭' to "T", '陶' to "T", '汤' to "T", '童' to "T", '涂' to "T",
        '王' to "W", '吴' to "W", '魏' to "W", '汪' to "W", '韦' to "W", '万' to "W", '武' to "W", '温' to "W", '文' to "W",
        '徐' to "X", '谢' to "X", '许' to "X", '萧' to "X", '肖' to "X", '夏' to "X", '熊' to "X", '薛' to "X", '解' to "X", '辛' to "X",
        '杨' to "Y", '于' to "Y", '叶' to "Y", '袁' to "Y", '余' to "Y", '姚' to "Y", '严' to "Y", '尹' to "Y", '闫' to "Y", '易' to "Y", '乐' to "Y",
        '张' to "Z", '赵' to "Z", '周' to "Z", '朱' to "Z", '郑' to "Z", '曾' to "Z", '钟' to "Z", '邹' to "Z", '章' to "Z", '詹' to "Z", '查' to "Z", '翟' to "Z", '祝' to "Z"
    )

    /** 懒加载 GBK 字符集，用于计算 GB2312 双字节区位码 */
    private val gbkCharset: Charset? by lazy {
        // 部分精简运行时若不支持 GBK，则返回 null 交由常用映射表兜底
        runCatching { Charset.forName("GBK") }.getOrNull()
    }

    /**
     * 获取联系人用于展示与索引的名称：优先使用非空昵称，无昵称时回退至 userId。
     *
     * @param user 联系人实体
     * @return 去首尾空白后的展示名称
     */
    fun displayName(user: User): String {
        // 优先取非空昵称
        val nick = user.nickname?.trim()
        // 昵称为空时回退至 userId
        return if (!nick.isNullOrEmpty()) nick else user.userId.trim()
    }

    /**
     * 计算指定名称对应的通讯录分组首字母（`A`–`Z` 或 `#`）。
     *
     * @param name 联系人展示名称
     * @return 大写英文字母 `A`..`Z` 或 `#`
     */
    fun firstLetter(name: String): String {
        // 去除首尾空白后取第一个字符
        val firstChar = name.trim().firstOrNull() ?: return "#"
        // ASCII 英文字母直接转大写返回
        if (firstChar in 'a'..'z' || firstChar in 'A'..'Z') {
            return firstChar.uppercaseChar().toString()
        }
        // 中日韩统一表意文字（汉字区间）走拼音提取
        if (firstChar in '\u4E00'..'\u9FFF') {
            // 1. 优先命中姓氏多音字与高频常用字表（确保多音姓氏如「曾→Z」「单→S」与测试样例 100% 准确）
            COMMON_HAN_MAP[firstChar]?.let { return it }
            // 2. Android API 29+ 优先调用系统 ICU Transliterator 转拉丁拼音
            transliterateFirstLetterApi29(firstChar)?.let { return it }
            // 3. 回退到 GB2312 一级汉字区位码区间映射
            gb2312FirstLetter(firstChar)?.let { return it }
        }
        // 数字、标点与其他非中英文字符归入 #
        return "#"
    }

    /**
     * 对联系人列表执行 A–Z / `#` 分组与排序。
     * - 分组顺序固定为 `A`..`Z` 在前，`#` 在最后；
     * - 同组内按展示名称小写与 userId 稳定升序排列。
     *
     * @param contacts 原始联系人列表
     * @return 已分组并排序的 [ContactSection] 列表
     */
    fun groupAndSort(contacts: List<User>): List<ContactSection> {
        // 空列表直接返回空分组
        if (contacts.isEmpty()) return emptyList()
        // 使用有序分组桶收集各首字母下的联系人
        val buckets = LinkedHashMap<String, MutableList<User>>()
        // 遍历所有联系人按首字母入桶
        for (user in contacts) {
            val letter = firstLetter(displayName(user))
            buckets.getOrPut(letter) { mutableListOf() }.add(user)
        }
        // 按 A–Z 在前、# 在后的标准字母顺序输出非空分组
        val result = mutableListOf<ContactSection>()
        for (letter in CONTACT_INDEX_LETTERS) {
            val list = buckets[letter] ?: continue
            // 组内按展示名（转小写）及 userId 升序排列保证顺序稳定
            val sorted = list.sortedWith(
                compareBy<User>(
                    { displayName(it).lowercase() },
                    { it.userId.lowercase() }
                )
            )
            result.add(ContactSection(letter = letter, contacts = sorted))
        }
        return result
    }

    /**
     * 在 Android API 29+ 上通过系统 `android.icu.text.Transliterator` 提取汉字拼音首字母。
     * 在低版本 Android 或纯 JVM 单元测试环境下自动返回 null。
     *
     * @param han 待转换汉字
     * @return 大写字母 `A`..`Z`，不可用或失败时返回 null
     */
    private fun transliterateFirstLetterApi29(han: Char): String? {
        // 仅在 Android 10 (API 29) 及以上调用 android.icu.text.Transliterator
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            // 使用系统 ICU 汉字转拉丁并去除声调符号
            val transliterator = android.icu.text.Transliterator.getInstance("Han-Latin; Latin-ASCII")
            // 转换单字并取出首个英文字母
            val latin = transliterator.transliterate(han.toString()).trim()
            val ch = latin.firstOrNull { it in 'a'..'z' || it in 'A'..'Z' }
            ch?.uppercaseChar()?.toString()
        }.getOrNull()
    }

    /**
     * 通过 GB2312 一级汉字双字节区位码区间表计算汉字拼音首字母。
     *
     * @param han 待转换汉字
     * @return 大写字母 `A`..`Z`，超出 GB2312 一级汉字范围时返回 null
     */
    private fun gb2312FirstLetter(han: Char): String? {
        // 获取 GBK 字符集（兼容 GB2312）
        val charset = gbkCharset ?: return null
        // 编码为字节数组，GB2312 汉字固定为 2 字节
        val bytes = han.toString().toByteArray(charset)
        if (bytes.size != 2) return null
        // 计算无符号双字节区位码值
        val code = ((bytes[0].toInt() and 0xFF) shl 8) or (bytes[1].toInt() and 0xFF)
        // 超出 GB2312 一级汉字有效范围（0xB0A1..0xD7F9）则返回 null
        if (code < 0xB0A1 || code > 0xD7F9) return null
        // 逆序查找命中的最高起始区间
        for (i in GB2312_BOUNDARIES.lastIndex downTo 0) {
            if (code >= GB2312_BOUNDARIES[i]) {
                return GB2312_LETTERS[i].toString()
            }
        }
        return null
    }
}
