package io.github.easemobcommunity.emkit.catalog

// 为 Catalog.kt 提供同包内的 Op / Intent 类型别名。
// 所有实体类（Conversation、Message、User、ContactRequest、Group、GroupMember 等）
// 均已由 spec/generated/kotlin/Catalog.kt 生成，此处不再重复定义。

import io.github.easemobcommunity.emkit.core.Intent as CoreIntent
import io.github.easemobcommunity.emkit.core.Op as CoreOp

/** 操作类型别名，供 Catalog.kt 中 Ops 定义引用 */
typealias Op<I, O> = CoreOp<I, O>

/** 意图类型别名，供 Catalog.kt 中 Intents 定义引用 */
typealias Intent<P> = CoreIntent<P>
