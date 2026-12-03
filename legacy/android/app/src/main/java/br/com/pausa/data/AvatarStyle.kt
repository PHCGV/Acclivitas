package br.com.pausa.data

enum class AvatarColor { BLUE, MINT, VIOLET }
enum class AvatarAccessory { NONE, BRACELET, STAR }
enum class AvatarHand { RIGHT, LEFT }

data class AvatarStyle(
    val pose: String = "wave",
    val color: AvatarColor = AvatarColor.BLUE,
    val accessory: AvatarAccessory = AvatarAccessory.NONE,
    val hand: AvatarHand = AvatarHand.RIGHT,
)

val SettingsEntity.avatarStyle: AvatarStyle
    get() = AvatarStyle(
        avatar,
        AvatarColor.entries.firstOrNull { it.name == avatarColor } ?: AvatarColor.BLUE,
        AvatarAccessory.entries.firstOrNull { it.name == avatarAccessory } ?: AvatarAccessory.NONE,
        AvatarHand.entries.firstOrNull { it.name == avatarHand } ?: AvatarHand.RIGHT,
    )
