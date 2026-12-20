package io.github.easemobcommunity.emkit

import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.ui.compose.CONTACT_INDEX_LETTERS
import io.github.easemobcommunity.emkit.ui.compose.ContactIndexHelper
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [ContactIndexHelper] 通讯录拼音首字母与 A–Z / # 分组排序 JVM 单元测试。
 */
class ContactIndexHelperTest {

    @Test
    fun firstLetter_chineseNames_resolveAccurateInitials() {
        // 验证核心中文姓名首字母映射（含多音字与常见姓氏）
        assertEquals("A", ContactIndexHelper.firstLetter("阿花"))
        assertEquals("C", ContactIndexHelper.firstLetter("陈小明"))
        assertEquals("D", ContactIndexHelper.firstLetter("杜杰"))
        assertEquals("L", ContactIndexHelper.firstLetter("林知夏"))
        assertEquals("S", ContactIndexHelper.firstLetter("苏婉清"))
        assertEquals("W", ContactIndexHelper.firstLetter("王芳"))
        assertEquals("Z", ContactIndexHelper.firstLetter("张伟"))
        assertEquals("Z", ContactIndexHelper.firstLetter("赵敏"))
        // 验证 GB2312 一级汉字区间回退（未在常用表显式枚举的汉字）
        assertEquals("B", ContactIndexHelper.firstLetter("北京"))
        assertEquals("G", ContactIndexHelper.firstLetter("广州"))
        assertEquals("H", ContactIndexHelper.firstLetter("杭州"))
        assertEquals("N", ContactIndexHelper.firstLetter("南京"))
    }

    @Test
    fun firstLetter_englishAndSpecialChars_resolveExpectedBucket() {
        // 英文小写与大写统一归一化为大写 A–Z
        assertEquals("A", ContactIndexHelper.firstLetter("alice"))
        assertEquals("B", ContactIndexHelper.firstLetter("Bob"))
        assertEquals("E", ContactIndexHelper.firstLetter("  emkit_user  "))
        assertEquals("Z", ContactIndexHelper.firstLetter("zoe"))
        // 数字、符号与空白统一归入 #
        assertEquals("#", ContactIndexHelper.firstLetter("12345"))
        assertEquals("#", ContactIndexHelper.firstLetter("_bot"))
        assertEquals("#", ContactIndexHelper.firstLetter("@admin"))
        assertEquals("#", ContactIndexHelper.firstLetter("   "))
        assertEquals("#", ContactIndexHelper.firstLetter(""))
    }

    @Test
    fun displayName_prefersNicknameAndFallsBackToUserId() {
        // 存在有效昵称时优先返回昵称
        assertEquals("林知夏", ContactIndexHelper.displayName(User(userId = "u_001", nickname = " 林知夏 ")))
        // 昵称为 null 或纯空白时回退至 userId
        assertEquals("emkit_a", ContactIndexHelper.displayName(User(userId = "emkit_a", nickname = null)))
        assertEquals("emkit_b", ContactIndexHelper.displayName(User(userId = "emkit_b", nickname = "   ")))
    }

    @Test
    fun groupAndSort_ordersAToZThenHashAndSortsWithinSection() {
        // 构造混合中文、英文、无昵称与数字开头的乱序联系人列表
        val input = listOf(
            User(userId = "999", nickname = "999客服"),
            User(userId = "u_zhao", nickname = "赵敏"),
            User(userId = "u_zhang", nickname = "张伟"),
            User(userId = "u_a", nickname = "阿花"),
            User(userId = "u_chen", nickname = "陈小明"),
            User(userId = "u_du", nickname = "杜杰"),
            User(userId = "u_lin", nickname = "林知夏"),
            User(userId = "u_su", nickname = "苏婉清"),
            User(userId = "u_wang", nickname = "王芳"),
            User(userId = "bob", nickname = null),
            User(userId = "alice", nickname = "Alice")
        )

        // 执行分组排序
        val sections = ContactIndexHelper.groupAndSort(input)

        // 校验分组顺序严格按 A–Z 升序且 # 垫底
        assertEquals(
            listOf("A", "B", "C", "D", "L", "S", "W", "Z", "#"),
            sections.map { it.letter }
        )

        // 校验 A 组包含 Alice 与 阿花
        val groupA = sections.first { it.letter == "A" }
        assertEquals(2, groupA.contacts.size)
        assertEquals(setOf("alice", "u_a"), groupA.contacts.map { it.userId }.toSet())

        // 校验无昵称用户 bob 回退 userId 归入 B 组
        val groupB = sections.first { it.letter == "B" }
        assertEquals(listOf("bob"), groupB.contacts.map { it.userId })

        // 校验 Z 组包含张伟与赵敏
        val groupZ = sections.first { it.letter == "Z" }
        assertEquals(setOf("u_zhang", "u_zhao"), groupZ.contacts.map { it.userId }.toSet())

        // 校验数字开头用户归入 # 组
        val groupHash = sections.last()
        assertEquals("#", groupHash.letter)
        assertEquals(listOf("999"), groupHash.contacts.map { it.userId })

        // 校验索引字母表完整包含 27 项（A–Z + #）
        assertEquals(27, CONTACT_INDEX_LETTERS.size)
        assertEquals("A", CONTACT_INDEX_LETTERS.first())
        assertEquals("#", CONTACT_INDEX_LETTERS.last())
    }
}
