package com.tarms.app.command

import com.tarms.app.security.validation.SecurityValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinksMediaAndSocialCommandTest {

    private val translator = LocalNaturalLanguageCommandTranslator()
    private val validator = CommandValidator(SecurityValidator())

    @Test
    fun `translates safe links across YouTube Facebook Instagram TikTok and web`() {
        assertEquals(
            CommandAction.OpenUrl("https://youtu.be/dQw4w9WgXcQ"),
            translator.translate("https://youtu.be/dQw4w9WgXcQ").action,
        )
        assertEquals(
            CommandAction.OpenUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
            translator.translate("open https://www.youtube.com/watch?v=dQw4w9WgXcQ").action,
        )
        assertEquals(
            CommandAction.OpenUrl("https://www.facebook.com/reel/123456789"),
            translator.translate("facebook reels open koro https://www.facebook.com/reel/123456789").action,
        )
        assertEquals(
            CommandAction.OpenUrl("https://instagram.com/reel/ABC123"),
            translator.translate("instagram.com/reel/ABC123").action,
        )
        assertEquals(
            CommandAction.OpenUrl("https://www.tiktok.com/@creator/video/987654"),
            translator.translate("https://www.tiktok.com/@creator/video/987654").action,
        )
        assertEquals(
            CommandAction.OpenUrl("https://example.com/article"),
            translator.translate("execute link https://example.com/article").action,
        )
    }

    @Test
    fun `rejects unsafe URL schemes and invalid URLs`() {
        assertTrue(translator.translate("javascript:alert(1)").action is CommandAction.Prohibited)
        assertEquals(
            CommandAction.Prohibited("Photos & Videos"),
            translator.translate("get my videos").action,
        )
        assertEquals(
            CommandAction.Prohibited("UNSAFE_URL_SCHEME"),
            translator.translate("open file:///etc/passwd").action,
        )
        assertEquals(
            CommandAction.Prohibited("UNSAFE_URL_SCHEME"),
            translator.translate("content://sms/inbox").action,
        )
        assertTrue(
            validator.validateAction(TranslatedCommand(CommandAction.OpenUrl("javascript:alert(1)"), 1f))
                is CommandValidationResult.Prohibited,
        )
        assertTrue(
            validator.validateAction(TranslatedCommand(CommandAction.OpenUrl("https://notadomain"), 1f))
                is CommandValidationResult.Invalid,
        )
        assertTrue(
            validator.validateAction(TranslatedCommand(CommandAction.OpenUrl("https://example.com/ok"), 1f))
                is CommandValidationResult.Valid,
        )
        val syntheticTokenPattern = "1234567:" + "A".repeat(25)
        assertTrue(
            validator.validateAction(
                TranslatedCommand(CommandAction.OpenUrl("https://example.com/?t=$syntheticTokenPattern"), 1f),
            ) is CommandValidationResult.Prohibited,
        )
    }

    @Test
    fun `translates video and reels playback controls in English Bangla and Banglish`() {
        assertEquals(CommandAction.MediaControl(MediaControlCommand.PAUSE), translator.translate("pause").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.PAUSE), translator.translate("video pause koro").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.PAUSE), translator.translate("ভিডিও পজ করো").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.PLAY), translator.translate("play video").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.PLAY), translator.translate("resume").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.PLAY_PAUSE), translator.translate("play pause").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.NEXT_REEL), translator.translate("next reel").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.NEXT_REEL), translator.translate("পরের রিল").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.PREVIOUS_REEL), translator.translate("previous reel").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.PREVIOUS_REEL), translator.translate("আগের রিল").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.NEXT), translator.translate("next video").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.NEXT), translator.translate("next vedio").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.PREVIOUS), translator.translate("previous video").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.REWIND), translator.translate("rewind video").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.FAST_FORWARD), translator.translate("fast forward").action)
        assertEquals(CommandAction.MediaControl(MediaControlCommand.STOP), translator.translate("stop video").action)
    }

    @Test
    fun `translates social channel and video handoff commands with typo tolerance`() {
        assertEquals(
            CommandAction.SocialPlatformAction(
                action = SocialActionType.SUBSCRIBE,
                targetUrl = "https://www.youtube.com/@MrBeast",
                targetQuery = null,
            ),
            translator.translate("subscribe https://www.youtube.com/@MrBeast").action,
        )
        assertEquals(
            CommandAction.SocialPlatformAction(
                action = SocialActionType.SUBSCRIBE,
                targetUrl = null,
                targetQuery = "@MrBeast",
            ),
            translator.translate("supcribe @MrBeast").action,
        )
        assertEquals(
            CommandAction.SocialPlatformAction(
                action = SocialActionType.UNSUBSCRIBE,
                targetUrl = "https://www.youtube.com/@MrBeast",
                targetQuery = null,
            ),
            translator.translate("unsubscribe https://www.youtube.com/@MrBeast").action,
        )
        assertEquals(
            CommandAction.SocialPlatformAction(
                action = SocialActionType.LIKE,
                targetUrl = "https://youtu.be/dQw4w9WgXcQ",
            ),
            translator.translate("like https://youtu.be/dQw4w9WgXcQ").action,
        )
        assertEquals(
            CommandAction.SocialPlatformAction(action = SocialActionType.LIKE),
            translator.translate("like this video").action,
        )
        assertEquals(
            CommandAction.SocialPlatformAction(action = SocialActionType.DISLIKE),
            translator.translate("dislike video").action,
        )
        assertEquals(
            CommandAction.SocialPlatformAction(action = SocialActionType.LIKE),
            translator.translate("লাইক করো").action,
        )
        assertEquals(
            CommandAction.SocialPlatformAction(action = SocialActionType.DISLIKE),
            translator.translate("ডিসলাইক করো").action,
        )
        assertEquals(
            CommandAction.SocialPlatformAction(
                action = SocialActionType.COMMENT,
                targetUrl = "https://youtu.be/dQw4w9WgXcQ",
                commentText = "nice video",
            ),
            translator.translate("comment nice video https://youtu.be/dQw4w9WgXcQ").action,
        )
        assertEquals(
            CommandAction.SocialPlatformAction(
                action = SocialActionType.COMMENT,
                targetUrl = null,
                commentText = "amazing content",
            ),
            translator.translate("video te comment koro amazing content").action,
        )
    }

    @Test
    fun `validates social actions and preserves legacy commands`() {
        assertTrue(
            validator.validateAction(
                TranslatedCommand(
                    CommandAction.SocialPlatformAction(SocialActionType.COMMENT, commentText = "   "),
                    0.9f,
                ),
            ) is CommandValidationResult.Invalid,
        )
        assertTrue(
            validator.validateAction(
                TranslatedCommand(
                    CommandAction.SocialPlatformAction(SocialActionType.COMMENT, commentText = "x".repeat(501)),
                    0.9f,
                ),
            ) is CommandValidationResult.Invalid,
        )
        val syntheticTokenPattern = "1234567:" + "A".repeat(25)
        assertTrue(
            validator.validateAction(
                TranslatedCommand(
                    CommandAction.SocialPlatformAction(SocialActionType.COMMENT, commentText = syntheticTokenPattern),
                    0.9f,
                ),
            ) is CommandValidationResult.Prohibited,
        )

        // Legacy & guard preservation
        assertTrue(translator.translate("play store e whatsapp install").action is CommandAction.OpenPlayStore)
        assertEquals(CommandAction.EmergencyStop, translator.translate("emergency stop").action)
        assertEquals(CommandAction.StopScreenShare, translator.translate("stop screen share").action)
        assertEquals(CommandAction.RepeatLastCommand, translator.translate("ager command abar koro").action)
        assertEquals(
            CommandAction.OpenAppAndSearch("youtube", "like button"),
            translator.translate("youtube e like button search koro").action,
        )
        assertFalse(translator.translate("i like apples").action is CommandAction.SocialPlatformAction)
    }

    @Test
    fun `structured json projection includes url media and social fields`() {
        val urlJson = translator.translate("https://youtu.be/dQw4w9WgXcQ").toStructuredJson()
        assertTrue(urlJson.contains("\"intent\":\"OPEN_URL\""))
        assertTrue(urlJson.contains("https://youtu.be/dQw4w9WgXcQ"))

        val mediaJson = translator.translate("next reel").toStructuredJson()
        assertTrue(mediaJson.contains("\"intent\":\"MEDIA_CONTROL\""))
        assertTrue(mediaJson.contains("\"command\":\"NEXT_REEL\""))

        val socialJson = translator.translate("comment nice video https://youtu.be/dQw4w9WgXcQ").toStructuredJson()
        assertTrue(socialJson.contains("\"intent\":\"SOCIAL_PLATFORM_ACTION\""))
        assertTrue(socialJson.contains("\"action\":\"COMMENT\""))
        assertTrue(socialJson.contains("\"comment\":\"nice video\""))
    }
}
