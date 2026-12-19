package io.github.easemobcommunity.emkit.core

/**
 * 动作按钮视觉样式（六端统一）。
 */
enum class EmActionStyle {
    /** 默认样式 */
    DEFAULT,
    /** 危险操作（如删除、解散、撤回） */
    DESTRUCTIVE,
    /** 主操作 */
    PRIMARY,
    /** 禁用态 */
    DISABLED
}

/**
 * 动作呈现位置（六端统一）。
 */
enum class EmActionPlacement {
    /** 菜单（长按菜单、底部面板、气泡菜单、加号面板等） */
    MENU,
    /** 前滑（右滑） */
    LEADING_SWIPE,
    /** 后滑（左滑） */
    TRAILING_SWIPE,
    /** 标题栏 */
    HEADER
}

/**
 * 六端统一的动作描述结构。
 * 用于长按菜单、加号面板、会话侧滑/长按、资料页与群详情页条目等。
 */
data class EmAction(
    /** 动作唯一标识，建议引用 Catalog 中的常量 */
    val id: String,
    /** 展示标题 */
    val label: String,
    /** 可选图标名称或标识 */
    val icon: String? = null,
    /** 视觉样式 */
    val style: EmActionStyle = EmActionStyle.DEFAULT,
    /** 可选副标题 */
    val subtitle: String? = null,
    /** 可选角标文案 */
    val badge: String? = null,
    /** 呈现位置 */
    val placement: EmActionPlacement = EmActionPlacement.MENU,
    /** 是否可见 */
    val visible: Boolean = true,
    /** 点击后执行的业务逻辑 */
    val perform: () -> Unit = {}
)
