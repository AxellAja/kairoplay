package com.kairoplay.app.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Semua ikon aplikasi dikumpulkan di satu tempat (material-icons-extended, varian Rounded)
 * agar mudah diganti jika Anda ingin set ikon lain.
 */
object KairoIcons {
    val Home: ImageVector = Icons.Rounded.Home
    val Now: ImageVector = Icons.Rounded.LiveTv
    val Top: ImageVector = Icons.Rounded.EmojiEvents
    val Watchlist: ImageVector = Icons.Rounded.Bookmark
    val WatchlistOutline: ImageVector = Icons.Rounded.BookmarkBorder
    val History: ImageVector = Icons.Rounded.History

    val Search: ImageVector = Icons.Rounded.Search
    val Close: ImageVector = Icons.Rounded.Close
    val Back: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack
    val Retry: ImageVector = Icons.Rounded.Refresh
    val Link: ImageVector = Icons.Rounded.Link
    val Tune: ImageVector = Icons.Rounded.Tune
    val ExpandMore: ImageVector = Icons.Rounded.ExpandMore
    val ClearAll: ImageVector = Icons.Rounded.DeleteSweep

    val Star: ImageVector = Icons.Rounded.Star
    val Movie: ImageVector = Icons.Rounded.Movie
    val Check: ImageVector = Icons.Rounded.Check
    val CheckCircle: ImageVector = Icons.Rounded.CheckCircle
    val Error: ImageVector = Icons.Rounded.ErrorOutline
    val Offline: ImageVector = Icons.Rounded.CloudOff

    val Play: ImageVector = Icons.Rounded.PlayArrow
    val Pause: ImageVector = Icons.Rounded.Pause
    val Replay10: ImageVector = Icons.Rounded.Replay10
    val Forward10: ImageVector = Icons.Rounded.Forward10
    val SkipNext: ImageVector = Icons.Rounded.SkipNext
    val SkipPrevious: ImageVector = Icons.Rounded.SkipPrevious
    val Fullscreen: ImageVector = Icons.Rounded.Fullscreen
    val FullscreenExit: ImageVector = Icons.Rounded.FullscreenExit
    val Speed: ImageVector = Icons.Rounded.Speed
    val VolumeUp: ImageVector = Icons.Rounded.VolumeUp
    val VolumeOff: ImageVector = Icons.Rounded.VolumeOff

    val Calendar: ImageVector = Icons.Rounded.CalendarMonth
    val Person: ImageVector = Icons.Rounded.Person
    val Bell: ImageVector = Icons.Rounded.NotificationsNone
    val BellActive: ImageVector = Icons.Rounded.NotificationsActive
    val SkipAhead: ImageVector = Icons.Rounded.FastForward
    val Quality: ImageVector = Icons.Rounded.HighQuality
    val Pip: ImageVector = Icons.Rounded.PictureInPictureAlt
    val Bolt: ImageVector = Icons.Rounded.Bolt

    val Clock: ImageVector = Icons.Rounded.AccessTime
    val Checklist: ImageVector = Icons.Rounded.CheckBox
    val People: ImageVector = Icons.Rounded.Group
    val Clan: ImageVector = Icons.Rounded.Groups
    val Settings: ImageVector = Icons.Rounded.Settings
    val Subscribed: ImageVector = Icons.Rounded.Subscriptions
    val Sort: ImageVector = Icons.Rounded.SwapVert
    val Eye: ImageVector = Icons.Rounded.Visibility
    val Premium: ImageVector = Icons.Rounded.WorkspacePremium
    val ChevronRight: ImageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight

    val Chat: ImageVector = Icons.Rounded.ChatBubbleOutline
    val Send: ImageVector = Icons.AutoMirrored.Rounded.Send
    val Reply: ImageVector = Icons.AutoMirrored.Rounded.Reply
    val Logout: ImageVector = Icons.AutoMirrored.Rounded.Logout
    val MoreVert: ImageVector = Icons.Rounded.MoreVert
    val Delete: ImageVector = Icons.Rounded.Delete
    val Flag: ImageVector = Icons.Rounded.Flag
    val Favorite: ImageVector = Icons.Rounded.Favorite
    val Lock: ImageVector = Icons.Rounded.Lock
    val Email: ImageVector = Icons.Rounded.Email
    val Add: ImageVector = Icons.Rounded.Add
    val Edit: ImageVector = Icons.Rounded.Edit
    val Donate: ImageVector = Icons.Rounded.VolunteerActivism
    val EyeOff: ImageVector = Icons.Rounded.VisibilityOff

    val Key: ImageVector = Icons.Rounded.VpnKey
    val Gift: ImageVector = Icons.Rounded.Redeem
    val PlayCircle: ImageVector = Icons.Rounded.PlayCircleFilled

    val Explore: ImageVector = Icons.Rounded.Explore
    val ForYou: ImageVector = Icons.Rounded.AutoAwesome
    val Genres: ImageVector = Icons.Rounded.Category
    val AlphaSort: ImageVector = Icons.Rounded.SortByAlpha
    val Dice: ImageVector = Icons.Rounded.Casino
    val Fire: ImageVector = Icons.Rounded.Whatshot
    val NewBadge: ImageVector = Icons.Rounded.NewReleases
    val Marathon: ImageVector = Icons.Rounded.PlaylistPlay
    val Country: ImageVector = Icons.Rounded.Public

    // Tahap 3: Profil hub, Leaderboard, Style Shop, gacha banner, dan Minigame.
    val Shop: ImageVector = Icons.Rounded.Storefront
    val GameController: ImageVector = Icons.Rounded.SportsEsports
    val Frame: ImageVector = Icons.Rounded.FilterFrames
    val Medal: ImageVector = Icons.Rounded.MilitaryTech
    val Coin: ImageVector = Icons.Rounded.MonetizationOn
    val Camera: ImageVector = Icons.Rounded.CameraAlt
    val Puzzle: ImageVector = Icons.Rounded.Extension
    val Quiz: ImageVector = Icons.Rounded.Quiz
    val ChessBoard: ImageVector = Icons.Rounded.GridView
    val Cards: ImageVector = Icons.Rounded.Style
    val Verified: ImageVector = Icons.Rounded.Verified

    /** Permata (diamond) digambar sendiri agar tidak bergantung pada ketersediaan ikon di pustaka. */
    val Diamond: ImageVector = ImageVector.Builder(
        name = "KairoDiamond",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6.2f, 3f)
            lineTo(17.8f, 3f)
            lineTo(22f, 9f)
            lineTo(12f, 21.5f)
            lineTo(2f, 9f)
            close()
        }
    }.build()
}
